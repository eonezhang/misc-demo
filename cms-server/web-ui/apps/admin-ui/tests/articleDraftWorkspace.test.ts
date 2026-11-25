import assert from 'node:assert/strict';
import test from 'node:test';
import { normalizeArticleResponse, type RawArticleResponse } from '../src/entities/article/lib/normalize';
import type { StaffIdentity } from '../src/entities/session';
import {
  appendDraftTag,
  createInitialDraftState,
  deriveEditorPermissions,
  editorArticleKey,
  formatDraftSaveError,
  hydrateDraftState,
  insertDraftMedia,
  replaceDraftState,
  resolveEditorArticle,
  toArticleDraftPayload,
} from '../src/pages/article-editor/model/articleDraftWorkspace';

const authorIdentity: StaffIdentity = {
  staffAccountId: 7,
  username: 'demo-editor',
  platformRole: null,
  permissions: [],
  sites: [{ siteCode: 'huatian', role: 'EDITOR', permissions: ['article:create', 'article:update', 'article:submit'] }],
};

function sampleResponse(overrides: Partial<RawArticleResponse> = {}): RawArticleResponse {
  return {
    id: 101,
    slug: 'spring-garden',
    title: '春日花园笔记',
    summary: '记录种下第一颗种子的清晨',
    bodyMarkdown: '## 第一节',
    bodyHtml: '<h2>第一节</h2>',
    coverMediaId: 12,
    coverMediaUrl: 'https://localhost:8081/uploads/huatian/202611/cover.jpg',
    accessPolicy: 'FREE',
    columnId: 3,
    tags: [{ id: 1, name: '花园时光' }],
    seo: { title: 'SEO 标题', description: 'SEO 描述', keywords: ['花园', '生活'] },
    publicationState: 'NOT_PUBLISHED',
    reviewState: 'DRAFT',
    publishAt: null,
    hasActiveRevision: true,
    slugImmutable: false,
    version: 1,
    authorId: 7,
    authorUsername: 'demo-editor',
    lastModifiedBy: 'demo-editor',
    createdAt: '2026-11-24T10:00:00Z',
    updatedAt: '2026-11-24T10:00:00Z',
    submission: null,
    warnings: [],
    ...overrides,
  };
}

test('normalizeArticleResponse maps warnings, dev cover URL, and live-frozen vs active-revision states', () => {
  const frozen = normalizeArticleResponse(
    sampleResponse({
      publicationState: 'PUBLISHED',
      reviewState: 'APPROVED',
      hasActiveRevision: false,
      slugImmutable: true,
      version: 3,
    })
  );
  assert.equal(frozen.coverMediaUrl, '/uploads/huatian/202611/cover.jpg');
  assert.equal(frozen.activeRevision, null);
  assert.equal(frozen.publishedVersion?.version, 3);
  assert.equal(frozen.hasUnpublishedChanges, false);

  const frozenPerms = deriveEditorPermissions(frozen, false, authorIdentity);
  assert.equal(frozenPerms.isEditable, true);
  assert.equal(frozenPerms.isSlugImmutable, true);
  assert.equal(frozenPerms.canSubmitReview, false);

  const revisedWhileLive = normalizeArticleResponse(
    sampleResponse({
      publicationState: 'PUBLISHED',
      reviewState: 'DRAFT',
      hasActiveRevision: true,
      slugImmutable: true,
      version: 4,
      warnings: [{ code: 'MEDIA_NOT_FOUND', mediaId: 999 }],
    })
  );
  assert.equal(revisedWhileLive.activeRevision?.version, 4);
  assert.equal(revisedWhileLive.hasUnpublishedChanges, true);
  assert.deepEqual(revisedWhileLive.submissionWarnings, ['正文中引用的媒体资源 #999 不存在或已被删除']);

  const revisedPerms = deriveEditorPermissions(revisedWhileLive, false, authorIdentity);
  assert.equal(revisedPerms.isEditable, true);
  assert.equal(revisedPerms.isSlugImmutable, true);
  assert.equal(revisedPerms.canSubmitReview, true);
});

test('articleDraftWorkspace enforces site maxTagsPerArticle, idempotent hydration, media placeholders, and conflict messages', () => {
  const article = normalizeArticleResponse(sampleResponse());
  const key = editorArticleKey('huatian', article.id);

  let state = hydrateDraftState(createInitialDraftState(), key, article);
  assert.equal(state.expectedVersion, 1);
  assert.deepEqual(state.tags, ['花园时光']);

  const editedTitleState = { ...state, title: '本地未保存标题' };
  const refetched = normalizeArticleResponse(sampleResponse({ title: '后台旧标题' }));
  assert.equal(hydrateDraftState(editedTitleState, key, refetched).title, '本地未保存标题');

  const saved = normalizeArticleResponse(sampleResponse({ version: 2, title: '保存后的标题' }));
  state = replaceDraftState(key, saved);
  assert.equal(state.expectedVersion, 2);
  assert.equal(resolveEditorArticle('huatian', 101, article, { siteCode: 'huatian', article: saved })?.version, 2);

  for (const tag of ['自然', '日常', '阅读', '摄影']) {
    const added = appendDraftTag(state, tag, 5);
    assert.equal(added.result, 'added');
    state = added.state;
  }
  assert.equal(appendDraftTag(state, '第六个超限标签', 5).result, 'limit');
  assert.equal(appendDraftTag(state, '  自然 ', 5).result, 'skipped');

  state = insertDraftMedia(state, {
    id: 55,
    originalFilename: 'clip.mp4',
    type: 'VIDEO',
  });
  assert.match(state.bodyMarkdown, /:::video\{55\}:::/);

  const payload = toArticleDraftPayload(state);
  assert.deepEqual(payload.seo?.keywords, ['花园', '生活']);

  const conflictMsg = formatDraftSaveError({
    status: 409,
    message: 'Version conflict',
    code: 'ARTICLE_VERSION_CONFLICT',
    problem: { currentVersion: 6, lastModifiedBy: 'demo-auditor' },
  });
  assert.match(conflictMsg, /demo-auditor/);
  assert.match(conflictMsg, /v6/);
});
