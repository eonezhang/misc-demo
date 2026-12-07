import {
  createApi,
  fetchBaseQuery,
  type BaseQueryFn,
  type FetchArgs,
  type FetchBaseQueryError,
} from '@reduxjs/toolkit/query/react';
import type { ApiError, ApiProblem } from './types';

function getCsrfToken(): string | null {
  const match = document.cookie.match(/(^|;)\s*XSRF-TOKEN\s*=\s*([^;]+)/);
  return match ? decodeURIComponent(match[2]) : null;
}

const rawBaseQuery = fetchBaseQuery({
  baseUrl: '/api/admin',
  credentials: 'include',
  responseHandler: 'content-type',
  prepareHeaders: (headers, { type }) => {
    // 所有 mutation 都是写请求（POST/PUT/PATCH/DELETE），需要带 CSRF 令牌
    if (type === 'mutation') {
      const token = getCsrfToken();
      if (token) headers.set('X-XSRF-TOKEN', token);
    }
    return headers;
  },
});

function toApiError(error: FetchBaseQueryError): ApiError {
  if (typeof error.status === 'number') {
    const problem =
      typeof error.data === 'object' && error.data !== null ? (error.data as ApiProblem) : undefined;
    return {
      status: error.status,
      message: problem?.detail || problem?.title || `请求失败 (${error.status})`,
      code: problem?.code,
      problem,
    };
  }
  return { status: 0, message: 'error' in error ? error.error : '网络请求失败' };
}

const adminBaseQuery: BaseQueryFn<string | FetchArgs, unknown, ApiError> = async (args, api, extra) => {
  const result = await rawBaseQuery(args, api, extra);
  return result.error ? { error: toApiError(result.error), meta: result.meta } : { data: result.data, meta: result.meta };
};

export const baseApi = createApi({
  reducerPath: 'adminApi',
  baseQuery: adminBaseQuery,
  tagTypes: [
    'Identity',
    'Article',
    'Topic',
    'TopicReview',
    'ReviewRecord',
    'Media',
    'Column',
    'Tag',
    'Staff',
    'SiteMember',
    'SiteConfig',
    'Homepage',
    'PlatformSite',
    'Role',
    'AuditLog',
    'WechatAccount',
    'WechatRemoteArticle',
    'WechatRemoteDetail',
    'WechatJob',
    'WechatArticleStatus',
  ],
  endpoints: () => ({}),
});
