import { baseApi, type PageResponse } from '../../../shared/api';
import {
  normalizeArticleDiff,
  normalizeArticleResponse,
  type RawArticleDiff,
  type RawArticleResponse,
} from '../lib/normalize';
import type {
  AdminArticle,
  ArticleDiff,
  ArticleDraftPayload,
  ArticleQueueParams,
  ReviewDecisionPayload,
  ReviewRecord,
} from '../model/types';

interface ArticleRef {
  siteCode: string;
  articleId: number;
}

const articlePath = ({ siteCode, articleId }: ArticleRef) =>
  `/sites/${encodeURIComponent(siteCode)}/articles/${articleId}`;

// 文章的任何写操作都会改变队列、详情与差异视图，统一以 Article 标签失效
export const articleApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getArticleQueue: builder.query<PageResponse<AdminArticle>, ArticleQueueParams>({
      query: ({ siteCode, status, sort, page = 0, size = 20 }) => ({
        url: `/sites/${encodeURIComponent(siteCode)}/review-queue`,
        params: { status, sort, page, size },
      }),
      transformResponse: (data: PageResponse<RawArticleResponse>) => ({
        ...data,
        items: data.items.map(normalizeArticleResponse),
      }),
      providesTags: ['Article'],
    }),
    getArticle: builder.query<AdminArticle, ArticleRef>({
      query: articlePath,
      transformResponse: normalizeArticleResponse,
      providesTags: ['Article'],
    }),
    getArticleDiff: builder.query<ArticleDiff, ArticleRef>({
      query: ref => `${articlePath(ref)}/diff`,
      transformResponse: (data: RawArticleDiff) => normalizeArticleDiff(data),
      providesTags: ['Article'],
    }),
    getReviewRecords: builder.query<ReviewRecord[], ArticleRef>({
      query: ref => `${articlePath(ref)}/reviews`,
      providesTags: ['ReviewRecord'],
    }),
    createArticle: builder.mutation<AdminArticle, { siteCode: string; payload: ArticleDraftPayload }>({
      query: ({ siteCode, payload }) => ({
        url: `/sites/${encodeURIComponent(siteCode)}/articles`,
        method: 'POST',
        body: payload,
      }),
      transformResponse: normalizeArticleResponse,
      // 提交的 tagNames 可能新建标签
      invalidatesTags: ['Article', 'Tag'],
    }),
    updateArticle: builder.mutation<
      AdminArticle,
      ArticleRef & { payload: ArticleDraftPayload & { expectedVersion: number } }
    >({
      query: ({ payload, ...ref }) => ({ url: articlePath(ref), method: 'PUT', body: payload }),
      transformResponse: normalizeArticleResponse,
      invalidatesTags: ['Article', 'Tag'],
    }),
    submitArticle: builder.mutation<
      AdminArticle,
      ArticleRef & { payload: { expectedVersion: number; note?: string } }
    >({
      query: ({ payload, ...ref }) => ({ url: `${articlePath(ref)}/submission`, method: 'POST', body: payload }),
      transformResponse: normalizeArticleResponse,
      invalidatesTags: ['Article'],
    }),
    withdrawSubmission: builder.mutation<AdminArticle, ArticleRef & { payload: { expectedVersion: number } }>({
      query: ({ payload, ...ref }) => ({
        url: `${articlePath(ref)}/submission/withdrawal`,
        method: 'POST',
        body: payload,
      }),
      transformResponse: normalizeArticleResponse,
      invalidatesTags: ['Article'],
    }),
    reviewArticle: builder.mutation<AdminArticle, ArticleRef & { payload: ReviewDecisionPayload }>({
      query: ({ payload, ...ref }) => ({ url: `${articlePath(ref)}/reviews`, method: 'POST', body: payload }),
      transformResponse: normalizeArticleResponse,
      invalidatesTags: ['Article', 'ReviewRecord'],
    }),
    withdrawArticle: builder.mutation<
      AdminArticle,
      ArticleRef & { payload: { expectedVersion: number; reason: string } }
    >({
      query: ({ payload, ...ref }) => ({ url: `${articlePath(ref)}/withdrawal`, method: 'POST', body: payload }),
      transformResponse: normalizeArticleResponse,
      invalidatesTags: ['Article'],
    }),
    cancelScheduledPublication: builder.mutation<
      AdminArticle,
      ArticleRef & { payload: { expectedVersion: number } }
    >({
      query: ({ payload, ...ref }) => ({
        url: `${articlePath(ref)}/scheduled-publication/cancellation`,
        method: 'POST',
        body: payload,
      }),
      transformResponse: normalizeArticleResponse,
      invalidatesTags: ['Article'],
    }),
    previewArticleBody: builder.mutation<{ html: string }, { siteCode: string; bodyMarkdown: string }>({
      query: ({ siteCode, bodyMarkdown }) => ({
        url: `/sites/${encodeURIComponent(siteCode)}/articles/preview`,
        method: 'POST',
        body: { bodyMarkdown },
      }),
    }),
    deleteArticle: builder.mutation<void, ArticleRef>({
      query: ref => ({ url: articlePath(ref), method: 'DELETE' }),
      invalidatesTags: ['Article'],
    }),
  }),
});

export const {
  useGetArticleQueueQuery,
  useGetArticleQuery,
  useGetArticleDiffQuery,
  useGetReviewRecordsQuery,
  useCreateArticleMutation,
  useUpdateArticleMutation,
  useSubmitArticleMutation,
  useWithdrawSubmissionMutation,
  useReviewArticleMutation,
  useWithdrawArticleMutation,
  useCancelScheduledPublicationMutation,
  usePreviewArticleBodyMutation,
  useDeleteArticleMutation,
} = articleApi;
