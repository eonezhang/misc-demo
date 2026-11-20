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
  return `/articles?column=${encodeURIComponent(columnCode)}`;
}
