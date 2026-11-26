const longDate = new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' });
const shortDate = new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: 'short', day: 'numeric' });

export function formatPublishedAt(publishedAt: string | null | undefined, style: 'long' | 'short'): string {
  if (!publishedAt) return '';
  return (style === 'long' ? longDate : shortDate).format(new Date(publishedAt));
}

const viewsFormat = new Intl.NumberFormat('zh-CN');

export function formatViews(views: number): string {
  return `${viewsFormat.format(views)} 次阅读`;
}

export function articlePath(slug: string): string {
  return `/articles/${slug}`;
}

export function columnArticlesPath(columnCode: string): string {
  return articleListPath({ columnCode });
}

export interface PublicArticleListPathOptions {
  siteCode?: string;
  columnCode?: string;
  tagSlug?: string;
  q?: string;
  sort?: string;
  page?: number;
}

export function normalizePublicTagSlug(label: string): string {
  return label.trim().toLowerCase();
}

export function articleListPath(options: PublicArticleListPathOptions = {}): string {
  const params = new URLSearchParams();
  if (options.siteCode) params.set('site', options.siteCode);
  if (options.columnCode) params.set('column', options.columnCode);
  if (options.tagSlug) params.set('tag', options.tagSlug);
  if (options.q) params.set('q', options.q);
  if (options.sort) params.set('sort', options.sort);
  if (options.page != null && options.page > 0) params.set('page', String(options.page));
  const query = params.toString();
  return query ? `/articles?${query}` : '/articles';
}
