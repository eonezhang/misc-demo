import { useCallback, useMemo, useState } from 'react';
import type { AuditLogFilters, AuditLogQuery } from './types';

const PAGE_SIZE = 20;

// 任一筛选条件变化都回到第一页
export function useAuditLogQuery() {
  const [filters, setFilters] = useState<AuditLogFilters>({ siteCode: '', eventType: '', operator: '' });
  const [page, setPage] = useState(0);

  const setFilter = useCallback((field: keyof AuditLogFilters, value: string) => {
    setFilters(prev => ({ ...prev, [field]: value }));
    setPage(0);
  }, []);

  const queryArgs = useMemo<AuditLogQuery>(
    () => ({
      siteCode: filters.siteCode.trim() || undefined,
      eventType: filters.eventType.trim() || undefined,
      operatorUsername: filters.operator.trim() || undefined,
      page,
      size: PAGE_SIZE,
    }),
    [filters, page]
  );

  return { filters, setFilter, setPage, queryArgs };
}
