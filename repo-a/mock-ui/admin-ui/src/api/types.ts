export interface SiteRoleIdentity {
  siteCode: string;
  role: string;
  permissions: string[];
  siteName?: string;
}

export interface StaffIdentity {
  staffAccountId: number;
  username: string;
  platformRole: string | null;
  permissions: string[];
  sites: SiteRoleIdentity[];
  siteMemberships?: SiteRoleIdentity[];
}

export interface ApiProblem {
  type?: string;
  title?: string;
  status: number;
  detail?: string;
  code?: string;
  expectedVersion?: number;
  currentVersion?: number;
  lastModifiedBy?: string;
  [key: string]: unknown;
}

export type PublicationState = 'NOT_PUBLISHED' | 'PUBLISHED' | 'WITHDRAWN';
export type ReviewState = 'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED';
export type PublicationType = 'INITIAL_PUBLICATION' | 'CONTENT_UPDATE' | 'REPUBLISH';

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
  accessPolicy: 'FREE' | 'SUBSCRIBED';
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
  accessPolicy: 'FREE' | 'SUBSCRIBED';
  publicationState: PublicationState;
  reviewState: ReviewState;
  publishAt: string | null;
  authorId: number;
  authorUsername: string;
  version: number;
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
  slugImmutable?: boolean;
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

export interface MediaItem {
  id: number;
  siteId: number;
  type: 'IMAGE' | 'VIDEO' | 'AUDIO';
  originalFilename: string;
  relativeAddress: string;
  thumbnailAddress: string | null;
  size: number;
  uploaderId: number;
  uploaderUsername: string;
  createdAt: string;
  url: string;
  thumbnailUrl: string | null;
}

export interface ColumnItem {
  id: number;
  code: string;
  name: string;
  parentId: number | null;
  parentCode: string | null;
  sortOrder: number;
  enabled: boolean;
  version: number;
  seo?: {
    title?: string;
    description?: string;
    keywords?: string[];
  };
}

export interface TagItem {
  id: number;
  name: string;
  normalizedName: string;
  active: boolean;
  referencedCount: number;
  version: number;
}

export interface SiteConfigItem {
  key: string;
  value: unknown;
  updatedAt: string;
  updatedBy: string;
}

export interface SiteConfigChange {
  key: string;
  oldValue: string | null;
  newValue: string;
  changedBy: string;
  changedAt: string;
}

export interface ModuleItemCommand {
  type: 'LATEST' | 'COLUMN' | 'FEATURED';
  size?: number;
  columnCode?: string;
  includeChildren?: boolean;
  articles?: Array<{ articleId: number; banner?: boolean }>;
}

export interface HomepageLayoutData {
  version: number;
  updatedAt: string;
  modules: ModuleItemCommand[];
}

export interface PlatformSite {
  code: string;
  name: string;
  enabled: boolean;
  createdAt: string;
}

export interface SiteMemberItem {
  staffAccountId: number;
  username: string;
  role: string;
  joinedAt: string;
}

export interface StaffAccountItem {
  id: number;
  username: string;
  enabled: boolean;
  createdAt: string;
}

export interface RolePermissions {
  role: string;
  permissions: string[];
}

export interface AuditLogItem {
  id: number;
  eventType: string;
  siteCode: string | null;
  operatorUsername: string;
  subjectUsername: string | null;
  clientIp: string;
  occurredAt: string;
}

export interface PageResponse<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
}
