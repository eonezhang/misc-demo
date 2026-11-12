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
        params: { ...params, tagSlug },
      }),
      transformResponse: (data: PageResponse<PublicArticleSummary>) => ({
        ...data,
        items: data.items.map(normalizeArticleSummary),
      }),
      // 从详情页返回列表时直接复用缓存结果
      keepUnusedDataFor: 300,
    }),
    getArticleDetail: builder.query<PublicArticleDetail, { siteCode: string; slug: string }>({
      query: ({ siteCode, slug }) =>
        `/sites/${encodeURIComponent(siteCode)}/articles/${encodeURIComponent(slug)}`,
      transformResponse: (data: PublicArticleDetail) => ({
        ...data,
        coverMediaUrl: normalizeMediaUrl(data.coverMediaUrl),
        bodyHtml: normalizeHtmlMediaUrls(data.bodyHtml),
      }),
    }),
  }),
});

export const { useGetArticlesQuery, useGetArticleDetailQuery } = articleApi;
