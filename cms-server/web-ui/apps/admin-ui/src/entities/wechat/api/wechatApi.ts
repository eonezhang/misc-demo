import { baseApi, type PageResponse } from '@/shared/api';
import type {
  WechatAccount,
  WechatAccountSettingsPayload,
  WechatArticleStatus,
  WechatImportPayload,
  WechatJob,
  WechatJobOperation,
  WechatJobState,
  WechatPreview,
  WechatRemoteArticle,
  WechatRemoteDetail,
  WechatVerification,
} from '../model/types';

const site = (siteCode: string) => `/sites/${encodeURIComponent(siteCode)}`;

export const wechatApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getWechatAccount: builder.query<WechatAccount, string>({
      query: siteCode => `${site(siteCode)}/wechat/account`,
      providesTags: ['WechatAccount'],
    }),
    updateWechatAccountSettings: builder.mutation<
      WechatAccount,
      { siteCode: string; payload: WechatAccountSettingsPayload }
    >({
      query: ({ siteCode, payload }) => ({
        url: `${site(siteCode)}/wechat/account/settings`,
        method: 'PUT',
        body: payload,
      }),
      invalidatesTags: ['WechatAccount'],
    }),
    verifyWechatAccount: builder.mutation<WechatVerification, string>({
      query: siteCode => ({
        url: `${site(siteCode)}/wechat/account/verifications`,
        method: 'POST',
        body: {},
      }),
      invalidatesTags: ['WechatAccount'],
    }),

    getWechatRemoteArticles: builder.query<
      PageResponse<WechatRemoteArticle>,
      { siteCode: string; source: 'DRAFT' | 'PUBLISHED'; page: number; size: number }
    >({
      query: ({ siteCode, source, page, size }) => ({
        url: `${site(siteCode)}/wechat/remote-articles`,
        params: { source, page, size },
      }),
      providesTags: ['WechatRemoteArticle'],
    }),
    getWechatRemoteDetail: builder.query<
      WechatRemoteDetail,
      { siteCode: string; source: 'DRAFT' | 'PUBLISHED'; sourceId: string }
    >({
      query: ({ siteCode, source, sourceId }) =>
        `${site(siteCode)}/wechat/remote-articles/${source}/${encodeURIComponent(sourceId)}`,
      providesTags: ['WechatRemoteDetail'],
    }),
    startWechatImport: builder.mutation<
      WechatJob,
      { siteCode: string; payload: WechatImportPayload }
    >({
      query: ({ siteCode, payload }) => ({
        url: `${site(siteCode)}/wechat/imports`,
        method: 'POST',
        body: payload,
      }),
      invalidatesTags: ['WechatJob', 'WechatRemoteArticle'],
    }),

    getWechatJobs: builder.query<
      PageResponse<WechatJob>,
      {
        siteCode: string;
        articleId?: number;
        operation?: WechatJobOperation;
        state?: WechatJobState;
        page?: number;
        size?: number;
      }
    >({
      query: ({ siteCode, articleId, operation, state, page = 0, size = 20 }) => ({
        url: `${site(siteCode)}/wechat/jobs`,
        params: {
          articleId: articleId || undefined,
          operation: operation || undefined,
          state: state || undefined,
          page,
          size,
        },
      }),
      providesTags: ['WechatJob'],
    }),
    getWechatJob: builder.query<WechatJob, { siteCode: string; jobId: number }>({
      query: ({ siteCode, jobId }) => `${site(siteCode)}/wechat/jobs/${jobId}`,
      providesTags: ['WechatJob'],
    }),
    retryWechatJob: builder.mutation<
      WechatJob,
      { siteCode: string; jobId: number; confirmUnknownResult: boolean; confirmOverwriteRemote?: boolean }
    >({
      query: ({ siteCode, jobId, confirmUnknownResult, confirmOverwriteRemote }) => ({
        url: `${site(siteCode)}/wechat/jobs/${jobId}/retries`,
        method: 'POST',
        body: { confirmUnknownResult, confirmOverwriteRemote: confirmOverwriteRemote ?? false },
      }),
      invalidatesTags: ['WechatJob', 'WechatArticleStatus'],
    }),

    getWechatArticleStatus: builder.query<
      WechatArticleStatus,
      { siteCode: string; articleId: number }
    >({
      query: ({ siteCode, articleId }) =>
        `${site(siteCode)}/articles/${articleId}/wechat/status`,
      providesTags: ['WechatArticleStatus', 'WechatJob'],
    }),
    previewWechatArticle: builder.mutation<
      WechatPreview,
      { siteCode: string; articleId: number; expectedVersion: number }
    >({
      query: ({ siteCode, articleId, expectedVersion }) => ({
        url: `${site(siteCode)}/articles/${articleId}/wechat/previews`,
        method: 'POST',
        body: { expectedVersion },
      }),
    }),
    syncWechatDraft: builder.mutation<
      WechatJob,
      {
        siteCode: string;
        articleId: number;
        expectedVersion: number;
        confirmOverwriteRemote?: boolean;
      }
    >({
      query: ({ siteCode, articleId, expectedVersion, confirmOverwriteRemote }) => ({
        url: `${site(siteCode)}/articles/${articleId}/wechat/draft-syncs`,
        method: 'POST',
        body: { expectedVersion, confirmOverwriteRemote: confirmOverwriteRemote ?? false },
      }),
      invalidatesTags: ['WechatArticleStatus', 'WechatJob'],
    }),
    deleteWechatDraft: builder.mutation<
      WechatJob,
      { siteCode: string; articleId: number; expectedVersion: number }
    >({
      query: ({ siteCode, articleId, expectedVersion }) => ({
        url: `${site(siteCode)}/articles/${articleId}/wechat/draft`,
        method: 'DELETE',
        params: { expectedVersion },
      }),
      invalidatesTags: ['WechatArticleStatus', 'WechatJob'],
    }),
    submitWechatPublication: builder.mutation<
      WechatJob,
      { siteCode: string; articleId: number; expectedVersion: number }
    >({
      query: ({ siteCode, articleId, expectedVersion }) => ({
        url: `${site(siteCode)}/articles/${articleId}/wechat/publication-submissions`,
        method: 'POST',
        body: { expectedVersion, confirmIrreversible: true },
      }),
      invalidatesTags: ['WechatArticleStatus', 'WechatJob'],
    }),
  }),
});

export const {
  useGetWechatAccountQuery,
  useUpdateWechatAccountSettingsMutation,
  useVerifyWechatAccountMutation,
  useGetWechatRemoteArticlesQuery,
  useGetWechatRemoteDetailQuery,
  useStartWechatImportMutation,
  useGetWechatJobsQuery,
  useGetWechatJobQuery,
  useRetryWechatJobMutation,
  useGetWechatArticleStatusQuery,
  usePreviewWechatArticleMutation,
  useSyncWechatDraftMutation,
  useDeleteWechatDraftMutation,
  useSubmitWechatPublicationMutation,
} = wechatApi;
