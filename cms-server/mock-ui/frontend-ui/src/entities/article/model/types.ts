export type AccessPolicy = 'FREE' | 'SUBSCRIBED';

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
  accessPolicy: AccessPolicy;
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
  accessPolicy: AccessPolicy;
  bodyHtml: string | null;
  coverMediaUrl: string | null;
  effectiveSeo: EffectiveSeo;
}

export interface ArticleListQuery {
  siteCode: string;
  columnCode?: string;
  tagSlug?: string;
  q?: string;
  sort?: string;
  page: number;
  size: number;
}
