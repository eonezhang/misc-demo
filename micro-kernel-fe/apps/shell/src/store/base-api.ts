/**
 * Shell 唯一 RTK Query baseApi。
 * 统一认证、错误规范化、trace；插件 endpoint 仅注入 /api/plugins/<id>/**。
 */

import { createApi, fetchBaseQuery, type BaseQueryFn, type FetchArgs, type FetchBaseQueryError } from '@reduxjs/toolkit/query/react';

export interface ShellApiError {
  status: number;
  message: string;
  code?: string;
}

const rawBaseQuery = fetchBaseQuery({
  baseUrl: '/api',
  credentials: 'include',
  responseHandler: 'content-type',
});

function toApiError(error: FetchBaseQueryError): ShellApiError {
  if (typeof error.status === 'number') {
    const problem =
      typeof error.data === 'object' && error.data !== null ? (error.data as { detail?: string; title?: string; code?: string }) : undefined;
    return {
      status: error.status,
      message: problem?.detail || problem?.title || `Request failed (${error.status})`,
      code: problem?.code,
    };
  }
  return { status: 0, message: 'error' in error ? error.error : 'Network request failed' };
}

const shellBaseQuery: BaseQueryFn<string | FetchArgs, unknown, ShellApiError> = async (args, api, extra) => {
  const result = await rawBaseQuery(args, api, extra);
  return result.error
    ? { error: toApiError(result.error), meta: result.meta }
    : { data: result.data, meta: result.meta };
};

export const baseApi = createApi({
  reducerPath: 'shellApi',
  baseQuery: shellBaseQuery,
  tagTypes: ['Plugin'],
  endpoints: () => ({}),
});
