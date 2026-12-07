/**
 * 公开 API 的真实响应形状。
 *
 * 这些类型对应后端 interfaces/dto 下的 record，不要照搬 SPA 里那套
 * effectiveSeo / canonicalUrl / ogImageUrl 的错误命名与嵌套。
 * 阅读数字段（views）存在但静态前台不渲染：ISR 下的计数低于真实读者数。
 */

export type AccessPolicy = "FREE" | "SUBSCRIBED";

export type PublicTag = {
  id: number;
  name: string;
};

/** 列表项与首页模块项共用的形状；banner 只在首页精选模块返回。 */
type PublicArticleBase = {
  slug: string;
  title: string;
  summary: string;
  columnCode: string | null;
  tags: PublicTag[];
  /** ISO-8601 时间串（后端 Instant）。 */
  publishedAt: string;
  views: number;
  accessPolicy: AccessPolicy;
  coverMediaUrl: string | null;
};

export type PublicArticleSummary = PublicArticleBase & {
  banner?: boolean;
};

export type PublicArticleSeo = {
  title: string | null;
  description: string | null;
  keywords: string[];
  shareImageUrl: string | null;
  effectiveTitle: string;
  effectiveDescription: string | null;
};

/** 详情：bodyHtml / bodyMarkdown 在正文被遮蔽时字段不存在（不是 null）。 */
export type PublicArticleDetail = PublicArticleBase & {
  preview: string;
  columnName: string | null;
  authorUsername: string | null;
  seo: PublicArticleSeo;
  bodyHtml?: string;
  bodyMarkdown?: string;
};

/** 站点配置的十二个键；未配置的文本为 null，列表为空数组。 */
export type SiteConfigValues = {
  siteName: string | null;
  tagline: string | null;
  logoMediaId: string | null;
  icpNumber: string | null;
  contactEmail: string | null;
  footerText: string | null;
  defaultKeywords: string[];
  timezone: string | null;
  maxTagsPerArticle: number | null;
  summaryMaxLength: number | null;
  mediaAccessPrefix: string | null;
  sitePublicBaseUrl: string | null;
};

export type SiteConfigConfigured = Record<keyof SiteConfigValues, boolean>;

export type PublicSiteConfigResponse = {
  siteCode: string;
  values: SiteConfigValues;
  configured: SiteConfigConfigured;
};

/** 前台导航树节点，已由后端按排序给出，只含启用栏目。 */
export type NavigationNode = {
  code: string;
  name: string;
  children: NavigationNode[];
};

export type HomepageModule = {
  type: string;
  columnCode: string | null;
  includeChildren: boolean;
  items: PublicArticleSummary[];
};

export type PublicHomepageResponse = {
  modules: HomepageModule[];
};

export type { PublicTopicSummary, PublicTopicView } from '@cms/components';
import type { PublicTopicView } from '@cms/components';

export type TopicSeoView = PublicTopicView['seo'];

export type PageResponse<T> = {
  items: T[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
};
