export type AccessPolicy = 'FREE' | 'SUBSCRIBED';

export interface PublicTag {
  id: number;
  name: string;
}

export interface PublicArticleSummary {
  slug: string;
  title: string;
  summary: string;
  columnCode: string;
  tags: PublicTag[];
  publishedAt: string;
  views: number;
  accessPolicy: AccessPolicy;
  coverMediaUrl: string | null;
  banner?: boolean | null;
}

export interface PublicArticleSeo {
  title: string | null;
  description: string | null;
  keywords: string[];
  shareImageUrl: string | null;
  effectiveTitle: string | null;
  effectiveDescription: string | null;
}

export interface PublicArticleDetail {
  slug: string;
  title: string;
  summary: string;
  preview: string;
  bodyMarkdown?: string;
  bodyHtml?: string;
  columnCode: string;
  columnName: string;
  tags: PublicTag[];
  publishedAt: string;
  views: number;
  accessPolicy: AccessPolicy;
  coverMediaUrl: string | null;
  seo: PublicArticleSeo;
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
