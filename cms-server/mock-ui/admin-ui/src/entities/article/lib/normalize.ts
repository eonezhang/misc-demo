import { normalizeHtmlMediaUrls, normalizeMediaUrl } from '../../../shared/api';
import type {
  ActiveRevision,
  AdminArticle,
  ArticleContentVersion,
  ArticleDiff,
  ArticleSeo,
} from '../model/types';

export type RawContentVersion = Partial<ArticleContentVersion> & {
  content?: Partial<ArticleContentVersion> | null;
  revisionId?: number;
  reviewState?: ActiveRevision['reviewState'];
  publishAt?: string | null;
  pendingPublishAt?: string | null;
  publicationType?: ActiveRevision['publicationType'];
  lastModifiedByUsername?: string | null;
  publishedAt?: string | null;
};

export type RawArticleResponse = Partial<AdminArticle> & {
  publishedVersion?: RawContentVersion | null;
  currentPublishedVersion?: RawContentVersion | null;
  activeRevision?: RawContentVersion | null;
  revision?: RawContentVersion | null;
};

export type RawArticleDiff = ArticleDiff & {
  currentPublishedVersion?: RawContentVersion | null;
  activeRevision?: RawContentVersion | null;
  fieldDiffs?: ArticleDiff['fields'];
  tagDiff?: ArticleDiff['tags'];
  bodyDiff?: ArticleDiff['body'];
};

function normalizeArticleMedia(article: AdminArticle): AdminArticle {
  article.coverMediaUrl = normalizeMediaUrl(article.coverMediaUrl);
  article.bodyHtml = normalizeHtmlMediaUrls(article.bodyHtml) || '';
  if (article.publishedVersion) {
    article.publishedVersion.coverMediaUrl = normalizeMediaUrl(article.publishedVersion.coverMediaUrl);
    article.publishedVersion.bodyHtml = normalizeHtmlMediaUrls(article.publishedVersion.bodyHtml) || '';
  }
  if (article.activeRevision) {
    article.activeRevision.coverMediaUrl = normalizeMediaUrl(article.activeRevision.coverMediaUrl);
    article.activeRevision.bodyHtml = normalizeHtmlMediaUrls(article.activeRevision.bodyHtml) || '';
  }
  return article;
}

const asTags = (value: unknown): AdminArticle['tags'] => {
  if (!Array.isArray(value)) return [];
  return value
    .filter((tag): tag is { id?: number; name?: string } => typeof tag === 'object' && tag !== null)
    .map(tag => ({ id: tag.id ?? 0, name: tag.name ?? '' }));
};

const asSeo = (value: unknown): ArticleSeo | undefined => {
  if (!value || typeof value !== 'object') return undefined;
  const seo = value as Record<string, unknown>;
  const keywords = Array.isArray(seo.keywords)
    ? seo.keywords.filter((keyword): keyword is string => typeof keyword === 'string')
    : undefined;
  return {
    title: typeof seo.title === 'string' ? seo.title : undefined,
    description: typeof seo.description === 'string' ? seo.description : undefined,
    keywords,
    ogImageMediaId: typeof seo.ogImageMediaId === 'number' ? seo.ogImageMediaId : undefined,
    shareImageMediaId: typeof seo.shareImageMediaId === 'number' ? seo.shareImageMediaId : undefined,
    effectiveTitle: typeof seo.effectiveTitle === 'string' ? seo.effectiveTitle : undefined,
    effectiveDescription: typeof seo.effectiveDescription === 'string' ? seo.effectiveDescription : undefined,
  };
};

function unwrapContentVersion(value: RawContentVersion | null | undefined): RawContentVersion | null {
  if (!value) return null;
  if (value.content) {
    return { ...value.content, ...value };
  }
  return value;
}

function normalizeContentVersion(
  value: RawContentVersion | null | undefined,
  fallback: Partial<ArticleContentVersion> & Partial<AdminArticle>,
): ArticleContentVersion | null {
  const source = unwrapContentVersion(value);
  if (!source) return null;
  return {
    id: source.id,
    version: source.version ?? fallback.version ?? 0,
    title: source.title ?? fallback.title ?? '',
    slug: source.slug ?? fallback.slug ?? '',
    summary: source.summary ?? fallback.summary ?? '',
    bodyMarkdown: source.bodyMarkdown ?? fallback.bodyMarkdown ?? '',
    bodyHtml: normalizeHtmlMediaUrls(source.bodyHtml ?? fallback.bodyHtml) || '',
    columnId: source.columnId ?? fallback.columnId ?? null,
    columnName: source.columnName ?? fallback.columnName ?? null,
    tags: asTags(source.tags ?? fallback.tags),
    coverMediaId: source.coverMediaId ?? fallback.coverMediaId ?? null,
    coverMediaUrl: normalizeMediaUrl(source.coverMediaUrl ?? fallback.coverMediaUrl),
    accessPolicy: source.accessPolicy ?? fallback.accessPolicy ?? 'FREE',
    seo: asSeo(source.seo ?? fallback.seo),
    authorId: source.authorId ?? fallback.authorId,
    authorUsername: source.authorUsername ?? fallback.authorUsername,
    lastModifiedBy: source.lastModifiedBy ?? fallback.lastModifiedBy,
    lastModifiedAt: source.lastModifiedAt ?? source.updatedAt ?? fallback.updatedAt,
    createdAt: source.createdAt ?? fallback.createdAt,
    updatedAt: source.updatedAt ?? fallback.updatedAt,
  };
}

/** Normalize both the current flat contract and the published/revision contract. */
export function normalizeArticleResponse(raw: RawArticleResponse): AdminArticle {
  const fallback: AdminArticle = {
    id: raw.id ?? 0,
    siteCode: raw.siteCode ?? '',
    title: raw.title ?? '',
    slug: raw.slug ?? '',
    summary: raw.summary ?? '',
    bodyMarkdown: raw.bodyMarkdown ?? '',
    bodyHtml: normalizeHtmlMediaUrls(raw.bodyHtml) || '',
    columnId: raw.columnId ?? null,
    columnName: raw.columnName ?? null,
    tags: asTags(raw.tags),
    coverMediaId: raw.coverMediaId ?? null,
    coverMediaUrl: normalizeMediaUrl(raw.coverMediaUrl),
    accessPolicy: raw.accessPolicy ?? 'FREE',
    publicationState: raw.publicationState ?? 'NOT_PUBLISHED',
    reviewState: raw.reviewState ?? 'DRAFT',
    publishAt: raw.publishAt ?? null,
    authorId: raw.authorId ?? 0,
    authorUsername: raw.authorUsername ?? '',
    version: raw.version ?? 0,
    submissionWarnings: raw.submissionWarnings ?? [],
    seo: asSeo(raw.seo),
    createdAt: raw.createdAt ?? '',
    updatedAt: raw.updatedAt ?? '',
    lastModifiedBy: raw.lastModifiedBy ?? null,
    publishedVersion: null,
    activeRevision: null,
    hasUnpublishedChanges: raw.hasUnpublishedChanges,
    pendingPublishAt: raw.pendingPublishAt ?? raw.publishAt ?? null,
    pendingRevisionReviewState: raw.pendingRevisionReviewState ?? raw.reviewState ?? null,
    publicationType: raw.publicationType ?? null,
    slugImmutable: raw.slugImmutable,
  };

  const publishedSource = raw.publishedVersion ?? raw.currentPublishedVersion;
  const revisionSource = raw.activeRevision ?? raw.revision;
  const publishedVersion = normalizeContentVersion(publishedSource, fallback);
  const normalizedRevision = normalizeContentVersion(revisionSource, fallback);
  const activeRevision = normalizedRevision
    ? {
        ...normalizedRevision,
        revisionId: revisionSource?.revisionId,
        reviewState: revisionSource?.reviewState ?? raw.pendingRevisionReviewState ?? raw.reviewState ?? 'DRAFT',
        publishAt: revisionSource?.publishAt ?? revisionSource?.pendingPublishAt ?? raw.pendingPublishAt ?? raw.publishAt ?? null,
        pendingPublishAt: revisionSource?.pendingPublishAt ?? revisionSource?.publishAt ?? raw.pendingPublishAt ?? raw.publishAt ?? null,
        publicationType: revisionSource?.publicationType ?? raw.publicationType ?? null,
        lastModifiedByUsername: revisionSource?.lastModifiedByUsername ?? revisionSource?.lastModifiedBy ?? raw.lastModifiedBy ?? null,
      }
    : null;

  const article: AdminArticle = {
    ...fallback,
    reviewState: activeRevision?.reviewState ?? fallback.reviewState,
    publishAt: activeRevision?.publishAt ?? fallback.publishAt,
    publishedVersion,
    activeRevision,
    hasUnpublishedChanges: raw.hasUnpublishedChanges ?? Boolean(activeRevision),
    pendingPublishAt: raw.pendingPublishAt ?? activeRevision?.pendingPublishAt ?? raw.publishAt ?? null,
    pendingRevisionReviewState: raw.pendingRevisionReviewState ?? activeRevision?.reviewState ?? raw.reviewState ?? null,
    publicationType: raw.publicationType ?? activeRevision?.publicationType ?? null,
    slugImmutable: raw.slugImmutable ?? Boolean(raw.publicationState === 'PUBLISHED' || publishedVersion),
  };

  // New responses may make the active Revision the canonical flat payload for editing.
  // Keep the flat fields aligned with it so existing forms and list cells remain usable.
  const editorVersion = activeRevision ?? publishedVersion;
  if (editorVersion) {
    article.title = editorVersion.title;
    article.slug = editorVersion.slug;
    article.summary = editorVersion.summary;
    article.bodyMarkdown = editorVersion.bodyMarkdown;
    article.bodyHtml = editorVersion.bodyHtml;
    article.columnId = editorVersion.columnId;
    article.columnName = editorVersion.columnName;
    article.tags = editorVersion.tags;
    article.coverMediaId = editorVersion.coverMediaId;
    article.coverMediaUrl = editorVersion.coverMediaUrl;
    article.accessPolicy = editorVersion.accessPolicy;
    article.seo = editorVersion.seo;
    article.lastModifiedBy = editorVersion.lastModifiedBy ?? article.lastModifiedBy;
    if (raw.version === undefined) {
      article.version = editorVersion.version;
    }
  }

  return normalizeArticleMedia(article);
}

export function normalizeArticleDiff(raw: RawArticleDiff): ArticleDiff {
  const baseline = normalizeContentVersion(raw.baseline ?? raw.currentPublishedVersion, {});
  const revision = normalizeContentVersion(raw.revision ?? raw.activeRevision, {});
  const normalizedRevision = revision
    ? {
        ...revision,
        revisionId: raw.revision?.revisionId ?? raw.activeRevision?.revisionId,
        reviewState: raw.revision?.reviewState ?? raw.activeRevision?.reviewState ?? 'DRAFT',
        publishAt: raw.revision?.publishAt ?? raw.activeRevision?.publishAt ?? null,
        pendingPublishAt: raw.revision?.pendingPublishAt ?? raw.activeRevision?.pendingPublishAt ?? null,
        publicationType: raw.revision?.publicationType ?? raw.activeRevision?.publicationType ?? raw.publicationType ?? null,
        lastModifiedByUsername: raw.revision?.lastModifiedByUsername ?? raw.activeRevision?.lastModifiedByUsername ?? null,
      }
    : null;

  return {
    ...raw,
    baseline: baseline as ArticleDiff['baseline'],
    revision: normalizedRevision as ArticleDiff['revision'],
    fields: raw.fields ?? raw.fieldDiffs ?? [],
    tags: raw.tags ?? raw.tagDiff ?? { added: [], removed: [], current: [] },
    body: raw.body ?? raw.bodyDiff ?? {
      baselineMarkdown: baseline?.bodyMarkdown ?? '',
      revisionMarkdown: revision?.bodyMarkdown ?? '',
      lineDiffs: [],
    },
    publishedVersion: raw.publishedVersion ?? baseline?.version ?? null,
    revisionVersion: raw.revisionVersion ?? revision?.version ?? null,
  };
}
