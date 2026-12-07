import { describe, expect, it } from 'vitest';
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
  sites: [{ siteCode: 'huatian', role: 'EDITOR', roles: ['EDITOR'], permissions: ['article:create', 'article:update', 'article:submit'] }],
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

describe('article draft workspace', () => {
  it('normalizes warnings, dev cover URLs, and revision states', () => {
    const frozen = normalizeArticleResponse(
      sampleResponse({
        publicationState: 'PUBLISHED',
        reviewState: 'APPROVED',
        hasActiveRevision: false,
        slugImmutable: true,
        version: 3,
      })
    );
    expect(frozen.coverMediaUrl).toBe('/uploads/huatian/202611/cover.jpg');
    expect(frozen.activeRevision).toBeNull();
    expect(frozen.publishedVersion?.version).toBe(3);
    expect(frozen.hasUnpublishedChanges).toBe(false);

    const frozenPerms = deriveEditorPermissions(frozen, false, authorIdentity);
    expect(frozenPerms.isEditable).toBe(true);
    expect(frozenPerms.isSlugImmutable).toBe(true);
    expect(frozenPerms.canSubmitReview).toBe(false);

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
    expect(revisedWhileLive.activeRevision?.version).toBe(4);
    expect(revisedWhileLive.hasUnpublishedChanges).toBe(true);
    expect(revisedWhileLive.submissionWarnings).toEqual([
      '正文中引用的媒体资源 #999 不存在或已被删除',
    ]);

    const revisedPerms = deriveEditorPermissions(revisedWhileLive, false, authorIdentity);
    expect(revisedPerms.isEditable).toBe(true);
    expect(revisedPerms.isSlugImmutable).toBe(true);
    expect(revisedPerms.canSubmitReview).toBe(true);
  });

  it('enforces tag limits, idempotent hydration, media placeholders, and conflict messages', () => {
    const article = normalizeArticleResponse(sampleResponse());
    const key = editorArticleKey('huatian', article.id);

    let state = hydrateDraftState(createInitialDraftState(), key, article);
    expect(state.expectedVersion).toBe(1);
    expect(state.tags).toEqual(['花园时光']);

    const editedTitleState = { ...state, title: '本地未保存标题' };
    const refetched = normalizeArticleResponse(sampleResponse({ title: '后台旧标题' }));
    expect(hydrateDraftState(editedTitleState, key, refetched).title).toBe('本地未保存标题');

    const saved = normalizeArticleResponse(sampleResponse({ version: 2, title: '保存后的标题' }));
    state = replaceDraftState(key, saved);
    expect(state.expectedVersion).toBe(2);
    expect(
      resolveEditorArticle('huatian', 101, article, { siteCode: 'huatian', article: saved })?.version
    ).toBe(2);

    for (const tag of ['自然', '日常', '阅读', '摄影']) {
      const added = appendDraftTag(state, tag, 5);
      expect(added.result).toBe('added');
      state = added.state;
    }
    expect(appendDraftTag(state, '第六个超限标签', 5).result).toBe('limit');
    expect(appendDraftTag(state, '  自然 ', 5).result).toBe('skipped');

    state = insertDraftMedia(state, {
      id: 55,
      originalFilename: 'clip.mp4',
      type: 'VIDEO',
    });
    expect(state.bodyMarkdown).toMatch(/:::video\{55\}:::/);

    const payload = toArticleDraftPayload(state);
    expect(payload.seo?.keywords).toEqual(['花园', '生活']);

    const conflictMsg = formatDraftSaveError({
      status: 409,
      message: 'Version conflict',
      code: 'ARTICLE_VERSION_CONFLICT',
      problem: { currentVersion: 6, lastModifiedBy: 'demo-auditor' },
    });
    expect(conflictMsg).toMatch(/demo-auditor/);
    expect(conflictMsg).toMatch(/v6/);
  });
});
