export interface SiteInfo {
  code: string;
  name: string;
  enabled: boolean;
}

export interface PublicSiteConfig {
  siteName?: string;
  tagline?: string;
  logoMediaId?: number;
  logoMediaUrl?: string;
  icpNumber?: string;
  contactEmail?: string;
  footerText?: string;
  defaultKeywords?: string;
  timezone?: string;
  maxTagsPerArticle?: number;
  summaryMaxLength?: number;
  mediaAccessPrefix?: string;
  sitePublicBaseUrl?: string;
  [key: string]: unknown;
}

export interface NavigationNode {
  code: string;
  name: string;
  sortOrder: number;
  children: NavigationNode[];
}

export interface PublicTag {
  id: number;
  name: string;
}

export interface PublicArticleSummary {
  id?: number;
  slug: string;
  title: string;
  summary: string;
  columnCode: string;
  tags: PublicTag[];
  publishedAt: string;
  views: number;
  accessPolicy: 'FREE' | 'SUBSCRIBED';
  coverMediaUrl: string | null;
}

export interface EffectiveSeo {
  title: string;
  description: string;
  keywords: string[];
  ogImageUrl: string | null;
  canonicalUrl: string | null;
}

export interface PublicArticleDetail {
  slug: string;
  title: string;
  summary: string;
  columnCode: string;
  tags: PublicTag[];
  publishedAt: string;
  views: number;
  accessPolicy: 'FREE' | 'SUBSCRIBED';
  bodyHtml: string | null;
  coverMediaUrl: string | null;
  effectiveSeo: EffectiveSeo;
}

export interface HomepageModule {
  type: 'LATEST' | 'COLUMN' | 'FEATURED';
  size?: number;
  columnCode?: string;
  bannerArticleId?: number;
  items: PublicArticleSummary[];
  articles: PublicArticleSummary[];
}

export interface PublicHomepage {
  siteCode: string;
  siteName: string;
  modules: HomepageModule[];
}

export interface PageResponse<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
}
