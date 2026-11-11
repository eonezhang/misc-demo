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

export interface ArticleTag {
  id: number;
  name: string;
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
  publicationState: 'NOT_PUBLISHED' | 'PUBLISHED' | 'WITHDRAWN';
  reviewState: 'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED';
  publishAt: string | null;
  authorId: number;
  authorUsername: string;
  version: number;
  submissionWarnings: string[];
  seo?: {
    title?: string;
    description?: string;
    keywords?: string[];
    ogImageMediaId?: number;
  };
  createdAt: string;
  updatedAt: string;
}

export interface ReviewRecord {
  id: number;
  conclusion: string;
  reason: string | null;
  reviewerUsername: string;
  reviewedAt: string;
  submissionNote: string | null;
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
