import React from 'react';
import { formatDateTime } from '@/shared/lib';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import type { AuditLogFilters, AuditLogItem } from '../model/types';
import { ArrowRight, ChevronLeft, ChevronRight, RefreshCw } from 'lucide-react';

interface PlatformAuditLogsViewProps {
  logs: AuditLogItem[];
  loading: boolean;
  refreshing: boolean;
  page: number;
  totalPages: number;
  totalCount: number;
  filters: AuditLogFilters;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  onFilterChange: (field: keyof AuditLogFilters, value: string) => void;
  onPageChange: (page: number) => void;
  onRefresh: () => void;
}

// 分页按钮：32px 见方的次要按钮
const pagerButton = `${ui.btnSecondary} ${ui.iconSm}`;

export const PlatformAuditLogsView: React.FC<PlatformAuditLogsViewProps> = ({
  logs,
  loading,
  refreshing,
  page,
  totalPages,
  totalCount,
  filters,
  toasts,
  onDismissToast,
  onFilterChange,
  onPageChange,
  onRefresh,
}) => {
  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <PageHeader
        title="跨站点安全审计日志"
        description="记录全平台与各站点的关键操作、提审审批与安全配置变动；日志不可篡改，可追溯查询"
        actions={
          <button
            type="button"
            onClick={onRefresh}
            className={`${ui.btnSecondary} ${ui.icon}`}
            title="刷新"
            aria-label="刷新"
          >
            <RefreshCw className={`w-[18px] h-[18px] text-fg-3 ${refreshing ? 'animate-spin' : ''}`} strokeWidth={1.5} />
          </button>
        }
      />

      {/* 筛选栏 */}
      <div className={`${ui.card} p-[var(--spacing-16)] grid grid-cols-1 sm:grid-cols-3 gap-[var(--spacing-16)]`}>
        <div>
          <label htmlFor="audit-filter-site" className={ui.label}>站点标识</label>
          <input
            id="audit-filter-site"
            type="text"
            placeholder="例如 huatian"
            value={filters.siteCode}
            onChange={(e) => onFilterChange('siteCode', e.target.value)}
            className={`${ui.input} font-mono`}
          />
        </div>
        <div>
          <label htmlFor="audit-filter-event" className={ui.label}>事件类型</label>
          <input
            id="audit-filter-event"
            type="text"
            placeholder="例如 ARTICLE_APPROVED"
            value={filters.eventType}
            onChange={(e) => onFilterChange('eventType', e.target.value)}
            className={`${ui.input} font-mono`}
          />
        </div>
        <div>
          <label htmlFor="audit-filter-operator" className={ui.label}>操作员工</label>
          <input
            id="audit-filter-operator"
            type="text"
            placeholder="例如 demo-admin"
            value={filters.operator}
            onChange={(e) => onFilterChange('operator', e.target.value)}
            className={ui.input}
          />
        </div>
      </div>

      {/* 审计日志表格 */}
      <div className={`${ui.card} overflow-hidden`}>
        {loading ? (
          <div className={ui.empty}>正在加载审计日志</div>
        ) : logs.length === 0 ? (
          <div className={ui.empty}>未查询到符合条件的审计日志</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left">
              <thead>
                <tr>
                  <th className={ui.th}>日志 ID</th>
                  <th className={ui.th}>事件类型</th>
                  <th className={ui.th}>所属站点</th>
                  <th className={ui.th}>操作员 / 目标</th>
                  <th className={ui.th}>客户端 IP</th>
                  <th className={ui.th}>发生时间</th>
                </tr>
              </thead>
              <tbody className="[&>tr:last-child>td]:border-b-0">
                {logs.map((log) => (
                  <tr key={log.id} className={ui.tr}>
                    <td className={`${ui.td} font-mono tabular-nums text-fg-3`}>#{log.id}</td>
                    <td className={ui.td}>
                      <span className={`${ui.tag} font-mono`}>{log.eventType}</span>
                    </td>
                    <td className={ui.td}>
                      {log.siteCode ? (
                        <span className={`${ui.tag} font-mono`}>{log.siteCode}</span>
                      ) : (
                        <span className="text-meta text-fg-3">平台全局</span>
                      )}
                    </td>
                    <td className={ui.td}>
                      <div className="flex items-center gap-[var(--spacing-6)] whitespace-nowrap">
                        <span className="font-medium text-fg">{log.operatorUsername}</span>
                        {log.subjectUsername && (
                          <>
                            <ArrowRight className="w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0 text-fg-3" strokeWidth={1.5} aria-label="操作目标" />
                            <span className="text-fg-3">{log.subjectUsername}</span>
                          </>
                        )}
                      </div>
                    </td>
                    <td className={`${ui.td} font-mono tabular-nums`}>{log.clientIp}</td>
                    <td className={`${ui.td} tabular-nums whitespace-nowrap`}>{formatDateTime(log.occurredAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* 分页 */}
        <div className="px-[var(--spacing-20)] py-[var(--spacing-12)] border-t border-line flex items-center justify-between gap-[var(--spacing-16)] text-meta text-fg-3">
          <div className="tabular-nums">
            共 <span className="font-medium text-fg">{totalCount}</span> 条记录，当前第{' '}
            <span className="font-medium text-fg">{page + 1}</span> / {Math.max(1, totalPages)} 页
          </div>
          <div className="flex items-center gap-[var(--spacing-8)]">
            <button
              type="button"
              onClick={() => onPageChange(page - 1)}
              disabled={page <= 0}
              className={pagerButton}
              aria-label="上一页"
            >
              <ChevronLeft className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
            </button>
            <button
              type="button"
              onClick={() => onPageChange(page + 1)}
              disabled={page + 1 >= totalPages}
              className={pagerButton}
              aria-label="下一页"
            >
              <ChevronRight className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
