import { baseApi, type PageResponse } from '../../../shared/api';
import type { AuditLogItem, AuditLogQuery } from '../model/types';

export const auditLogApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getAuditLogs: builder.query<PageResponse<AuditLogItem>, AuditLogQuery>({
      query: params => {
        const sp = new URLSearchParams();
        if (params.siteCode) sp.set('siteCode', params.siteCode);
        if (params.eventType) sp.set('eventType', params.eventType);
        if (params.operatorUsername) sp.set('operatorUsername', params.operatorUsername);
        if (params.from) sp.set('from', params.from);
        if (params.to) sp.set('to', params.to);
        sp.set('page', String(params.page ?? 0));
        sp.set('size', String(params.size ?? 25));
        return `/audit-logs?${sp.toString()}`;
      },
      providesTags: ['AuditLog'],
    }),
  }),
});

export const { useGetAuditLogsQuery } = auditLogApi;
