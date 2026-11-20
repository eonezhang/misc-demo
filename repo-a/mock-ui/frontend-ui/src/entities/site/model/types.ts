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
