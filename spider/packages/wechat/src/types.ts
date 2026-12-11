/** 公众号侧内容的两种来源；接口不同，外部 ID 的命名空间也不同。 */
export const RemoteSource = {
  DRAFT: "DRAFT",
  PUBLISHED: "PUBLISHED",
} as const;
export type RemoteSource = (typeof RemoteSource)[keyof typeof RemoteSource];

/** publish_status 映射；未知数值落为 FAILED，不让平台新增状态变成不可解释的值。 */
export const PublishStatus = {
  NONE: "NONE",
  PUBLISHING: "PUBLISHING",
  PUBLISHED: "PUBLISHED",
  ORIGINALITY_FAILED: "ORIGINALITY_FAILED",
  FAILED: "FAILED",
  PLATFORM_REVIEW_REJECTED: "PLATFORM_REVIEW_REJECTED",
  DELETED: "DELETED",
  BANNED: "BANNED",
} as const;
export type PublishStatus = (typeof PublishStatus)[keyof typeof PublishStatus];

const STATUS_BY_CODE: Record<number, PublishStatus> = {
  0: PublishStatus.PUBLISHED,
  1: PublishStatus.PUBLISHING,
  2: PublishStatus.ORIGINALITY_FAILED,
  4: PublishStatus.PLATFORM_REVIEW_REJECTED,
  5: PublishStatus.DELETED,
  6: PublishStatus.BANNED,
};

export const publishStatusOf = (code: number): PublishStatus =>
  STATUS_BY_CODE[code] ?? PublishStatus.FAILED;

/** 草稿箱接口要求的一篇图文；html 里的图片必须已经是微信图床地址。 */
export interface Draft {
  title: string;
  html: string;
  thumbMediaId: string;
  author?: string;
  digest?: string;
  contentSourceUrl?: string;
  needOpenComment?: boolean;
  onlyFansCanComment?: boolean;
}

/** 列表条目；sourceId 在 DRAFT 下是 media_id，在 PUBLISHED 下是 article_id。 */
export interface RemoteArticleSummary {
  source: RemoteSource;
  sourceId: string;
  title: string;
  author: string;
  digest: string;
  coverUrl: string;
  updatedAt: Date | null;
  remoteUrl: string;
}

export interface RemotePage {
  items: RemoteArticleSummary[];
  total: number;
  offset: number;
  count: number;
}

/** 远程文章详情；html 是微信原始正文，只应在导入链路内部使用。 */
export interface RemoteArticle {
  source: RemoteSource;
  sourceId: string;
  title: string;
  author: string;
  digest: string;
  html: string;
  contentSourceUrl: string;
  coverUrl: string;
  updatedAt: Date | null;
  remoteUrl: string | null;
}

export interface PublicationResult {
  publishId: string;
  status: PublishStatus;
  articleId: string | null;
  articleUrl: string | null;
}