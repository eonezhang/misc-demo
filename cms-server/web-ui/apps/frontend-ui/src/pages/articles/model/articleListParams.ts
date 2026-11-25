export interface ArticleListParams {
  columnCode: string;
  tagSlug: string;
  q: string;
  sort: string;
  page: number;
}

export type ArticleListParamKey = 'column' | 'tag' | 'q' | 'sort' | 'page';

const DEFAULT_SORT = '-publishedAt';

export function parseArticleListParams(searchParams: URLSearchParams): ArticleListParams {
  const rawPage = Number.parseInt(searchParams.get('page') || '0', 10);
  return {
    columnCode: searchParams.get('column') || '',
    tagSlug: searchParams.get('tag') || '',
    q: searchParams.get('q') || '',
    sort: searchParams.get('sort') || DEFAULT_SORT,
    page: Number.isNaN(rawPage) || rawPage < 0 ? 0 : rawPage,
  };
}

export function clampArticleListPage(page: number, totalPages: number): number {
  if (totalPages <= 0) return 0;
  return Math.min(page, totalPages - 1);
}
