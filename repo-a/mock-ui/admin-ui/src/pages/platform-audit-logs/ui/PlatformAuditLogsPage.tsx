import React from 'react';
import { useToasts, useErrorToast } from '../../../shared/ui';
import { useGetAuditLogsQuery } from '../api/auditLogApi';
import type { AuditLogItem } from '../model/types';
import { useAuditLogQuery } from '../model/useAuditLogQuery';
import { PlatformAuditLogsView } from './PlatformAuditLogsView';

const EMPTY_LOGS: AuditLogItem[] = [];

export const PlatformAuditLogsPage: React.FC = () => {
  const { toasts, addToast, dismissToast } = useToasts();
  const { filters, setFilter, setPage, queryArgs } = useAuditLogQuery();

  // 用 data 保留上一次响应：加载下一页期间页码与总数仍以最近一次响应为准
  const { data, isFetching, error, refetch } = useGetAuditLogsQuery(queryArgs);
  useErrorToast(error, '获取审计日志失败', addToast);

  return (
    <PlatformAuditLogsView
      logs={data?.items ?? EMPTY_LOGS}
      loading={isFetching && !data}
      refreshing={isFetching}
      page={data?.page ?? 0}
      totalPages={data?.totalPages ?? 1}
      totalCount={data?.total ?? 0}
      filters={filters}
      toasts={toasts}
      onDismissToast={dismissToast}
      onFilterChange={setFilter}
      onPageChange={setPage}
      onRefresh={refetch}
    />
  );
};
