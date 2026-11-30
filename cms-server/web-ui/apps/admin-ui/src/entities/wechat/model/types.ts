export interface WechatAccount {
  siteCode: string;
  configured: boolean;
  enabled: boolean;
  appIdMasked: string | null;
  defaultAuthor: string | null;
  commentEnabled: boolean;
  onlyFansCanComment: boolean;
  lastVerifiedAt: string | null;
  lastVerificationErrorCode: string | null;
  version: number;
  publishLimit: number;
  publishUsed: number;
  publishRemaining: number;
}

export interface WechatAccountSettingsPayload {
  expectedVersion: number;
  enabled: boolean;
  defaultAuthor: string;
  commentEnabled: boolean;
  onlyFansCanComment: boolean;
}

export interface WechatVerification {
  verified: boolean;
  checkedAt: string;
  errorCode: string | null;
  message: string | null;
}

export interface WechatJob {
  jobId: number;
  articleId: number;
  operation: string;
  state: string;
  attempts: number;
  retryOfJobId: number | null;
  remoteMediaId: string | null;
  remoteArticleId: string | null;
  remoteUrl: string | null;
  importedArticleId: number | null;
  publishStatus: string;
  publishStatusLabel: string;
  errorCode: string | null;
  errorMessage: string | null;
  createdBy: string | null;
  createdAt: string;
  startedAt: string | null;
  completedAt: string | null;
}

export interface WechatRemoteArticle {
  source: 'DRAFT' | 'PUBLISHED';
  sourceId: string;
  title: string;
  author: string | null;
  digest: string | null;
  coverUrl: string | null;
  updatedAt: string | null;
  imported: boolean;
  importedArticleId: number | null;
  remoteUrl: string | null;
}

export interface WechatRemoteDetail extends WechatRemoteArticle {
  contentPreview: string;
  contentSourceUrl: string | null;
}

export interface WechatArticleStatus {
  articleId: number;
  articleVersion: number;
  accountState: string;
  link: {
    state: string;
    syncedVersion: number | null;
    outOfDate: boolean;
    remoteMediaId: string | null;
    remoteArticleId: string | null;
    remoteUrl: string | null;
    publishStatus: string;
    publishStatusLabel: string;
    publishCheckedAt: string | null;
    lastSyncedAt: string | null;
    lastErrorCode: string | null;
  };
  activeJob: WechatJob | null;
  publishRemaining: number;
  capabilities: {
    canSyncDraft: boolean;
    canSubmitPublication: boolean;
    canDeleteDraft: boolean;
    blockedReasons: string[];
  };
}

export interface WechatPreviewIssue {
  code: string;
  message: string;
  field: string | null;
}

export interface WechatPreview {
  articleId: number;
  articleVersion: number;
  title: string;
  author: string | null;
  digest: string | null;
  contentHtml: string;
  contentSourceUrl: string | null;
  cover: { mediaId: number; url: string | null; bytes: number; needsUpload: boolean };
  images: { mediaId: number; bytes: number; needsUpload: boolean; willCompress: boolean }[];
  warnings: WechatPreviewIssue[];
  blockingProblems: WechatPreviewIssue[];
  syncable: boolean;
}

export interface WechatImportPayload {
  source: 'DRAFT' | 'PUBLISHED';
  sourceId: string;
  slug?: string;
  columnId?: number;
}

export type WechatJobOperation =
  | 'SYNC_DRAFT'
  | 'SUBMIT_PUBLICATION'
  | 'DELETE_DRAFT'
  | 'IMPORT_ARTICLE';

export type WechatJobState = 'PENDING' | 'RUNNING' | 'SUCCEEDED' | 'FAILED' | 'UNKNOWN';
