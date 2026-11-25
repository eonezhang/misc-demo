import { normalizeHtmlMediaUrls, normalizeMediaUrl } from '../../../shared/lib';
import type {
  ActiveRevision,
  AdminArticle,
  ArticleContentVersion,
  ArticleDiff,
  ArticleResourceWarning,
  ArticleSeo,
  PublishedVersion,
} from '../model/types';

export interface RawArticleWarning {
  code: string;
  mediaId?: number | null;
}

export interface RawArticleSubmission {
  submittedAt: string;
  submittedBy?: number | null;
  submittedByUsername?: string | null;
  note?: string | null;
}

/** 精确对齐后端 ArticleResponse 的单一跨栈契约，不再维护多套猜测式嵌套字段。 */
export interface RawArticleResponse {
  id: number;
  slug: string | null;
  title: string;
  summary: string;
  bodyMarkdown: string;
  bodyHtml: string;
  coverMediaId: number | null;
  coverMediaUrl?: string | null;
  accessPolicy: AdminArticle['accessPolicy'];
  columnId: number | null;
  tags?: Array<{ id: number; name: string }>;
  seo?: ArticleSeo | null;
  publicationState: AdminArticle['publicationState'];
  reviewState: AdminArticle['reviewState'];
  publishAt: string | null;
  hasActiveRevision?: boolean;
  slugImmutable?: boolean;
  version: number;
  authorId: number;
  authorUsername: string | null;
  lastModifiedBy: string | null;
  createdAt: string;
  updatedAt: string;
  submission?: RawArticleSubmission | null;
  warnings?: RawArticleWarning[];
}

export type RawDiffContentVersion = Partial<ArticleContentVersion> & {
  revisionId?: number;
  reviewState?: ActiveRevision['reviewState'];
  publishAt?: string | null;
  pendingPublishAt?: string | null;
  publicationType?: ActiveRevision['publicationType'];
  lastModifiedByUsername?: string | null;
  publishedAt?: string | null;
};

export interface RawArticleDiff {
  articleId: number;
  publicationType?: ArticleDiff['publicationType'];
  baseline: RawDiffContentVersion | null;
  revision: RawDiffContentVersion | null;
  publishedVersion: number | null;
  revisionVersion: number | null;
  fields: ArticleDiff['fields'];
  tags: ArticleDiff['tags'];
  body: ArticleDiff['body'];
}

export function formatResourceWarning(warning: ArticleResourceWarning): string {
  if (warning.code === 'MEDIA_NOT_FOUND') {
    return warning.mediaId != null
      ? `正文中引用的媒体资源 #${warning.mediaId} 不存在或已被删除`
      : '正文中引用了不存在或已删除的媒体资源';
  }
  return warning.mediaId != null ? `${warning.code} (媒体 #${warning.mediaId})` : warning.code;
}

function toContentVersion(raw: RawArticleResponse, coverMediaUrl: string | null, bodyHtml: string): ArticleContentVersion {
  return {
    version: raw.version,
    title: raw.title ?? '',
    slug: raw.slug ?? '',
    summary: raw.summary ?? '',
    bodyMarkdown: raw.bodyMarkdown ?? '',
    bodyHtml,
    columnId: raw.columnId ?? null,
    columnName: null,
    tags: raw.tags ?? [],
    coverMediaId: raw.coverMediaId ?? null,
    coverMediaUrl,
    accessPolicy: raw.accessPolicy ?? 'FREE',
    seo: raw.seo ?? undefined,
    authorId: raw.authorId,
    authorUsername: raw.authorUsername ?? '',
    lastModifiedBy: raw.lastModifiedBy,
    lastModifiedAt: raw.updatedAt,
    createdAt: raw.createdAt,
    updatedAt: raw.updatedAt,
  };
}

export function normalizeArticleResponse(raw: RawArticleResponse): AdminArticle {
  const coverMediaUrl = normalizeMediaUrl(raw.coverMediaUrl);
  const bodyHtml = normalizeHtmlMediaUrls(raw.bodyHtml) || '';
  const hasActiveRevision =
    raw.hasActiveRevision ?? !(raw.reviewState === 'APPROVED' && raw.publishAt == null);
  const isPublished = raw.publicationState === 'PUBLISHED';
  const slugImmutable = raw.slugImmutable ?? isPublished;
  const warnings: ArticleResourceWarning[] = (raw.warnings ?? []).map(item => ({
    code: item.code,
    mediaId: item.mediaId ?? null,
  }));

  const snapshot = toContentVersion(raw, coverMediaUrl, bodyHtml);
  const activeRevision: ActiveRevision | null = hasActiveRevision
    ? {
        ...snapshot,
        reviewState: raw.reviewState,
        publishAt: raw.publishAt,
        pendingPublishAt: raw.publishAt,
        lastModifiedByUsername: raw.lastModifiedBy,
      }
    : null;
  // 当文章处于已上线冻结态（尚无新的活动 Revision）时，顶层快照即为当前线上版本；
  // 若已开启新的活动 Revision，则详细线上基准由 /diff 按需加载，此处标记存在未发布修改。
  const publishedVersion: PublishedVersion | null = isPublished && !hasActiveRevision
    ? {
        ...snapshot,
        publishedAt: raw.updatedAt,
      }
    : null;

  return {
    id: raw.id,
    siteCode: '',
    title: raw.title ?? '',
    slug: raw.slug ?? '',
    summary: raw.summary ?? '',
    bodyMarkdown: raw.bodyMarkdown ?? '',
    bodyHtml,
    columnId: raw.columnId ?? null,
    columnName: null,
    tags: raw.tags ?? [],
    coverMediaId: raw.coverMediaId ?? null,
    coverMediaUrl,
    accessPolicy: raw.accessPolicy ?? 'FREE',
    publicationState: raw.publicationState,
    reviewState: raw.reviewState,
    publishAt: raw.publishAt ?? null,
    hasActiveRevision,
    slugImmutable,
    authorId: raw.authorId,
    authorUsername: raw.authorUsername ?? '',
    version: raw.version,
    warnings,
    submissionWarnings: warnings.map(formatResourceWarning),
    seo: raw.seo ?? undefined,
    createdAt: raw.createdAt,
    updatedAt: raw.updatedAt,
    lastModifiedBy: raw.lastModifiedBy,
    publishedVersion,
    activeRevision,
    hasUnpublishedChanges: isPublished && hasActiveRevision,
    pendingPublishAt: raw.publishAt ?? null,
    pendingRevisionReviewState: hasActiveRevision ? raw.reviewState : null,
    publicationType: null,
  };
}

function normalizeDiffVersion(source: RawDiffContentVersion | null): ArticleContentVersion | null {
  if (!source) return null;
  return {
    id: source.id,
    version: source.version ?? 0,
    title: source.title ?? '',
    slug: source.slug ?? '',
    summary: source.summary ?? '',
    bodyMarkdown: source.bodyMarkdown ?? '',
    bodyHtml: normalizeHtmlMediaUrls(source.bodyHtml) || '',
    columnId: source.columnId ?? null,
    columnName: source.columnName ?? null,
    tags: source.tags ?? [],
    coverMediaId: source.coverMediaId ?? null,
    coverMediaUrl: normalizeMediaUrl(source.coverMediaUrl),
    accessPolicy: source.accessPolicy ?? 'FREE',
    seo: source.seo,
    authorId: source.authorId,
    authorUsername: source.authorUsername,
    lastModifiedBy: source.lastModifiedBy,
    lastModifiedAt: source.lastModifiedAt ?? source.updatedAt ?? null,
    createdAt: source.createdAt,
    updatedAt: source.updatedAt,
  };
}

export function normalizeArticleDiff(raw: RawArticleDiff): ArticleDiff {
  const baselineVersion = normalizeDiffVersion(raw.baseline);
  const revisionVersion = normalizeDiffVersion(raw.revision);
  return {
    articleId: raw.articleId,
    publicationType: raw.publicationType ?? null,
    baseline: baselineVersion
      ? { ...baselineVersion, publishedAt: raw.baseline?.publishedAt ?? null }
      : null,
    revision: revisionVersion
      ? {
          ...revisionVersion,
          revisionId: raw.revision?.revisionId,
          reviewState: raw.revision?.reviewState ?? 'DRAFT',
          publishAt: raw.revision?.publishAt ?? null,
          pendingPublishAt: raw.revision?.pendingPublishAt ?? raw.revision?.publishAt ?? null,
          publicationType: raw.revision?.publicationType ?? raw.publicationType ?? null,
          lastModifiedByUsername:
            raw.revision?.lastModifiedByUsername ?? raw.revision?.lastModifiedBy ?? null,
        }
      : null,
    publishedVersion: raw.publishedVersion,
    revisionVersion: raw.revisionVersion,
    fields: raw.fields ?? [],
    tags: raw.tags ?? { added: [], removed: [], current: [] },
    body: raw.body ?? {
      baselineMarkdown: baselineVersion?.bodyMarkdown ?? '',
      revisionMarkdown: revisionVersion?.bodyMarkdown ?? '',
      lineDiffs: [],
    },
  };
}
