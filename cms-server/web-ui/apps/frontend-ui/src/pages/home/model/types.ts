import type { PublicArticleSummary } from '../../../entities/article';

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
