import { baseApi, normalizeHtmlMediaUrls, normalizeMediaUrl, type PageResponse } from '../../../shared/api';
import type { ArticleListQuery, PublicArticleDetail, PublicArticleSummary } from '../model/types';

export function normalizeArticleSummary(article: PublicArticleSummary): PublicArticleSummary {
  return { ...article, coverMediaUrl: normalizeMediaUrl(article.coverMediaUrl) };
}

export const articleApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getArticles: builder.query<PageResponse<PublicArticleSummary>, ArticleListQuery>({
      query: ({ siteCode, tagSlug, ...params }) => ({
        url: tagSlug
          ? `/sites/${encodeURIComponent(siteCode)}/tags/${encodeURIComponent(tagSlug)}/articles`
          : `/sites/${encodeURIComponent(siteCode)}/articles`,
        params,
      }),
      transformResponse: (data: PageResponse<PublicArticleSummary>) => ({
        ...data,
        items: data.items.map(normalizeArticleSummary),
      }),
      providesTags: (result, _error, arg) =>
        result ? [{ type: 'PublicArticle' as const, id: arg.siteCode }] : [],
      keepUnusedDataFor: 300,
    }),
    getArticleDetail: builder.query<PublicArticleDetail, { siteCode: string; slug: string }>({
      query: ({ siteCode, slug }) =>
        `/sites/${encodeURIComponent(siteCode)}/articles/${encodeURIComponent(slug)}`,
      transformResponse: (data: PublicArticleDetail) => ({
        ...data,
        coverMediaUrl: normalizeMediaUrl(data.coverMediaUrl),
        bodyHtml: data.bodyHtml == null ? undefined : normalizeHtmlMediaUrls(data.bodyHtml) ?? undefined,
      }),
      providesTags: (_result, _error, arg) => [
        { type: 'PublicArticle' as const, id: `${arg.siteCode}:${arg.slug}` },
      ],
    }),
  }),
});

export const { useGetArticlesQuery, useGetArticleDetailQuery } = articleApi;
