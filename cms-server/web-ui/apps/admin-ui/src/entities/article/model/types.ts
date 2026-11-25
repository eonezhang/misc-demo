export type PublicationState = 'NOT_PUBLISHED' | 'PUBLISHED' | 'WITHDRAWN';
export type ReviewState = 'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED';
export type PublicationType = 'INITIAL_PUBLICATION' | 'CONTENT_UPDATE' | 'REPUBLISH';
export type AccessPolicy = 'FREE' | 'SUBSCRIBED';

export interface ArticleTag {
  id: number;
  name: string;
}

export interface ArticleSeo {
  title?: string;
  description?: string;
  keywords?: string[];
  ogImageMediaId?: number;
  shareImageMediaId?: number;
  effectiveTitle?: string;
  effectiveDescription?: string;
}

/**
 * The content snapshot used by either the live PublishedVersion or an active Revision.
 * The API adapter fills optional compatibility fields when an older flat response is used.
 */
export interface ArticleContentVersion {
  id?: number;
  version: number;
  title: string;
  slug: string;
  summary: string;
  bodyMarkdown: string;
  bodyHtml: string;
  columnId: number | null;
  columnName: string | null;
  tags: ArticleTag[];
  coverMediaId: number | null;
  coverMediaUrl: string | null;
  accessPolicy: AccessPolicy;
  seo?: ArticleSeo;
  authorId?: number;
  authorUsername?: string;
  lastModifiedBy?: string | null;
  lastModifiedAt?: string | null;
  createdAt?: string;
  updatedAt?: string;
}

export interface PublishedVersion extends ArticleContentVersion {
  publishedAt?: string | null;
}

export interface ActiveRevision extends ArticleContentVersion {
  revisionId?: number;
  reviewState: ReviewState;
  publishAt?: string | null;
  pendingPublishAt?: string | null;
  publicationType?: PublicationType | null;
  lastModifiedByUsername?: string | null;
}

export interface ArticleResourceWarning {
  code: string;
  mediaId?: number | null;
}

export interface AdminArticle {
  id: number;
  siteCode: string;
  title: string;
  slug: string;
  summary: string;
  bodyMarkdown: string;
  bodyHtml: string;
  columnId: number | null;
  columnName: string | null;
  tags: ArticleTag[];
  coverMediaId: number | null;
  coverMediaUrl: string | null;
  accessPolicy: AccessPolicy;
  publicationState: PublicationState;
  reviewState: ReviewState;
  publishAt: string | null;
  hasActiveRevision: boolean;
  slugImmutable: boolean;
  authorId: number;
  authorUsername: string;
  version: number;
  warnings: ArticleResourceWarning[];
  submissionWarnings: string[];
  seo?: ArticleSeo;
  createdAt: string;
  updatedAt: string;
  lastModifiedBy?: string | null;
  publishedVersion?: PublishedVersion | null;
  activeRevision?: ActiveRevision | null;
  hasUnpublishedChanges?: boolean;
  pendingPublishAt?: string | null;
  pendingRevisionReviewState?: ReviewState | null;
  publicationType?: PublicationType | null;
}

export interface ArticleFieldDiff {
  field: string;
  label?: string;
  oldValue: unknown;
  newValue: unknown;
  changed?: boolean;
}

export interface ArticleTagDiff {
  added: ArticleTag[];
  removed: ArticleTag[];
  current: ArticleTag[];
}

export type MarkdownDiffKind = 'UNCHANGED' | 'ADDED' | 'REMOVED';

export interface MarkdownLineDiff {
  kind: MarkdownDiffKind;
  lines: string[];
}

export interface ArticleBodyDiff {
  baselineMarkdown: string;
  revisionMarkdown: string;
  lineDiffs: MarkdownLineDiff[];
}

export interface ArticleDiff {
  articleId: number;
  publicationType?: PublicationType | null;
  baseline: PublishedVersion | null;
  revision: ActiveRevision | null;
  publishedVersion: number | null;
  revisionVersion: number | null;
  fields: ArticleFieldDiff[];
  tags: ArticleTagDiff;
  body: ArticleBodyDiff;
}

export interface ReviewRecord {
  id: number;
  conclusion: string;
  reason: string | null;
  reviewerUsername: string;
  reviewedAt: string;
  submissionNote: string | null;
  revisionId?: number | null;
  revisionVersion?: number | null;
  publicationType?: PublicationType | null;
}

export interface ArticleQueueParams {
  siteCode: string;
  status?: ReviewState;
  sort?: string;
  page?: number;
  size?: number;
}

export interface ArticleDraftPayload {
  title: string;
  slug?: string;
  summary?: string;
  bodyMarkdown?: string;
  columnId?: number;
  tagNames?: string[];
  coverMediaId?: number;
  accessPolicy?: AccessPolicy;
  seo?: {
    title?: string;
    description?: string;
    keywords?: string[];
    ogImageMediaId?: number;
  };
}

export interface ReviewDecisionPayload {
  expectedVersion: number;
  decision: 'APPROVE' | 'REJECT';
  reason?: string;
  // ISO-8601 UTC
  publishAt?: string;
}
