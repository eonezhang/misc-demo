import type { AccessPolicy, AdminArticle, ArticleDraftPayload } from '../../../entities/article';
import type { MediaItem } from '../../../entities/media';
import type { StaffIdentity } from '../../../entities/session';
import { errorMessage, isApiError } from '../../../shared/lib';
import type { ArticleEditorPermissions } from './types';

export const DEFAULT_MAX_TAGS_PER_ARTICLE = 10;

export type AddTagResult = 'added' | 'skipped' | 'limit';

export interface RememberedEditorArticle {
  siteCode: string;
  article: AdminArticle;
}

export interface ArticleDraftState {
  title: string;
  slug: string;
  summary: string;
  bodyMarkdown: string;
  columnId: number | undefined;
  tags: string[];
  newTagInput: string;
  coverMediaId: number | undefined;
  coverMediaUrl: string | null;
  accessPolicy: AccessPolicy;
  expectedVersion: number;
  seoTitle: string;
  seoDesc: string;
  seoKeywords: string;
  hydratedKey: string | null;
}

export const editorArticleKey = (siteCode: string, articleId: number): string =>
  `${siteCode}:${articleId}`;

export function createInitialDraftState(): ArticleDraftState {
  return {
    title: '',
    slug: '',
    summary: '',
    bodyMarkdown: '',
    columnId: undefined,
    tags: [],
    newTagInput: '',
    coverMediaId: undefined,
    coverMediaUrl: null,
    accessPolicy: 'FREE',
    expectedVersion: 0,
    seoTitle: '',
    seoDesc: '',
    seoKeywords: '',
    hydratedKey: null,
  };
}

function fromAdminArticle(article: AdminArticle, key: string): ArticleDraftState {
  return {
    title: article.title,
    slug: article.slug,
    summary: article.summary || '',
    bodyMarkdown: article.bodyMarkdown || '',
    columnId: article.columnId || undefined,
    tags: (article.tags || []).map(tag => tag.name),
    newTagInput: '',
    coverMediaId: article.coverMediaId || undefined,
    coverMediaUrl: article.coverMediaUrl || null,
    accessPolicy: article.accessPolicy,
    expectedVersion: article.version,
    seoTitle: article.seo?.title || '',
    seoDesc: article.seo?.description || '',
    seoKeywords: article.seo?.keywords?.join(', ') || '',
    hydratedKey: key,
  };
}

/** 同一篇文章（siteCode:id）只首次回填一次，防止后台重新拉取覆盖正在输入的草稿。 */
export function hydrateDraftState(
  state: ArticleDraftState,
  key: string,
  article: AdminArticle
): ArticleDraftState {
  if (state.hydratedKey === key) {
    return state;
  }
  return fromAdminArticle(article, key);
}

/** 写操作成功后用最新权威快照对齐表单与 expectedVersion。 */
export function replaceDraftState(key: string, article: AdminArticle): ArticleDraftState {
  return fromAdminArticle(article, key);
}

/** 协调 RTK Query 查询缓存与刚完成的写响应，避免重新拉取窗口期内版本回退。 */
export function resolveEditorArticle(
  siteCode: string,
  articleId: number | undefined,
  fetched: AdminArticle | undefined,
  remembered: RememberedEditorArticle | null
): AdminArticle | null {
  if (articleId === undefined) {
    return null;
  }
  const rememberedIsNewer =
    remembered != null &&
    remembered.siteCode === siteCode &&
    remembered.article.id === articleId &&
    (!fetched || remembered.article.version > fetched.version);
  return rememberedIsNewer ? remembered.article : (fetched ?? null);
}

/**
 * 推导后台编辑工作台的操作许可：
 * - 已上线且尚无活动 Revision（liveFrozen）：允许编辑（首次保存将开启新 Active Revision），但未保存前不可直接提审；
 * - 已上线且存在活动草稿/打回 Revision：允许继续编辑，且作者本人可执行 Submit for Review。
 */
export function deriveEditorPermissions(
  article: AdminArticle | null,
  isNew: boolean,
  identity: StaffIdentity | null
): ArticleEditorPermissions {
  const isAuthor = isNew || (identity != null && identity.staffAccountId === article?.authorId);
  const isPublishedArticle =
    article?.publicationState === 'PUBLISHED' || Boolean(article?.publishedVersion);
  const hasActiveRevision = Boolean(article?.hasActiveRevision ?? article?.activeRevision);
  const isSlugImmutable = Boolean(article?.slugImmutable ?? isPublishedArticle);
  const activeEditable = article?.reviewState === 'DRAFT' || article?.reviewState === 'REJECTED';
  const isEditable = isNew || activeEditable || (isPublishedArticle && !hasActiveRevision);
  const canSubmitReview =
    !isNew &&
    isAuthor &&
    activeEditable &&
    (article?.publicationState !== 'PUBLISHED' || hasActiveRevision);
  return { isAuthor, isPublishedArticle, isSlugImmutable, isEditable, canSubmitReview };
}

export function generateDraftSlug(state: ArticleDraftState): ArticleDraftState {
  if (state.slug || !state.title) {
    return state;
  }
  const generated = state.title
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '');
  if (generated.length < 4) {
    return state;
  }
  return { ...state, slug: generated };
}

export function appendDraftTag(
  state: ArticleDraftState,
  tagName: string,
  maxTags: number = DEFAULT_MAX_TAGS_PER_ARTICLE
): { state: ArticleDraftState; result: AddTagResult } {
  const trimmed = tagName.trim();
  if (!trimmed) {
    return { state, result: 'skipped' };
  }
  const normalizedTarget = trimmed.toLowerCase();
  if (state.tags.some(existing => existing.toLowerCase() === normalizedTarget)) {
    return { state: { ...state, newTagInput: '' }, result: 'skipped' };
  }
  if (state.tags.length >= maxTags) {
    return { state, result: 'limit' };
  }
  return {
    state: {
      ...state,
      tags: [...state.tags, trimmed],
      newTagInput: '',
    },
    result: 'added',
  };
}

export function removeDraftTag(state: ArticleDraftState, tagName: string): ArticleDraftState {
  return {
    ...state,
    tags: state.tags.filter(tag => tag !== tagName),
  };
}

export function setDraftCover(
  state: ArticleDraftState,
  item: Pick<MediaItem, 'id' | 'url' | 'thumbnailUrl'>
): ArticleDraftState {
  return {
    ...state,
    coverMediaId: item.id,
    coverMediaUrl: item.thumbnailUrl || item.url,
  };
}

export function clearDraftCover(state: ArticleDraftState): ArticleDraftState {
  return {
    ...state,
    coverMediaId: undefined,
    coverMediaUrl: null,
  };
}

export function buildMediaPlaceholderSnippet(
  item: Pick<MediaItem, 'id' | 'originalFilename' | 'type'>
): string {
  if (item.type === 'VIDEO') {
    return `\n:::video{${item.id}}:::\n`;
  }
  if (item.type === 'AUDIO') {
    return `\n:::audio{${item.id}}:::\n`;
  }
  return `\n![${item.originalFilename}](media://${item.id})\n`;
}

export function insertDraftMedia(
  state: ArticleDraftState,
  item: Pick<MediaItem, 'id' | 'originalFilename' | 'type'>
): ArticleDraftState {
  return {
    ...state,
    bodyMarkdown: state.bodyMarkdown + buildMediaPlaceholderSnippet(item),
  };
}

export function toArticleDraftPayload(state: ArticleDraftState): ArticleDraftPayload {
  const keywords = state.seoKeywords
    .split(/[,，]/)
    .map(item => item.trim())
    .filter(Boolean);
  return {
    title: state.title.trim(),
    slug: state.slug.trim() || undefined,
    summary: state.summary.trim() || undefined,
    bodyMarkdown: state.bodyMarkdown,
    columnId: state.columnId,
    tagNames: state.tags,
    coverMediaId: state.coverMediaId,
    accessPolicy: state.accessPolicy,
    seo: {
      title: state.seoTitle.trim() || undefined,
      description: state.seoDesc.trim() || undefined,
      keywords: keywords.length > 0 ? keywords : undefined,
    },
  };
}

export function formatDraftSaveError(err: unknown): string {
  if (isApiError(err) && err.status === 409) {
    if (err.code === 'PUBLISHED_ARTICLE_SLUG_IMMUTABLE') {
      return '已发布文章的永久链接（Slug）不可修改';
    }
    if (err.code === 'ARTICLE_SLUG_CONFLICT') {
      return '该永久链接（Slug）已被本站其他文章占用';
    }
    return `版本冲突 (409)：文章已被 ${err.problem?.lastModifiedBy || '他人'} 修改，当前最新版本为 v${err.problem?.currentVersion}`;
  }
  return errorMessage(err, '保存失败');
}

export function formatDraftSubmitError(err: unknown): string {
  if (
    isApiError(err) &&
    (err.code === 'ARTICLE_SUBMISSION_REJECTED' || err.code === 'SUBMISSION_PROBLEMS')
  ) {
    return `提审未通过检查：${err.problem?.detail || '请检查栏目、标签上限与媒体引用'}`;
  }
  return errorMessage(err, '提审失败');
}
