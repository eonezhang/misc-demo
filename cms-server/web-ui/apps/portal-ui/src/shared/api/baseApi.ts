import {
  createApi,
  fetchBaseQuery,
  type BaseQueryFn,
  type FetchArgs,
  type FetchBaseQueryError,
} from '@reduxjs/toolkit/query/react';
import type { ApiError, ApiProblem } from './types';

const rawBaseQuery = fetchBaseQuery({ baseUrl: '/api/public' });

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

const publicBaseQuery: BaseQueryFn<string | FetchArgs, unknown, ApiError> = async (args, api, extra) => {
  const result = await rawBaseQuery(args, api, extra);
  return result.error ? { error: toApiError(result.error), meta: result.meta } : result;
};

export const baseApi = createApi({
  reducerPath: 'publicApi',
  baseQuery: publicBaseQuery,
  tagTypes: ['PublicSite', 'PublicArticle', 'PublicHomepage', 'PublicTopic'],
  endpoints: () => ({}),
});
