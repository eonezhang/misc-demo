import React, { useState, useEffect } from 'react';
import { adminApi } from '../api/client';
import { AuditLogItem } from '../api/types';
import { ToastContainer, ToastMessage } from '../components/Toast';
import {
  FileText,
  RefreshCw,
  User,
  ChevronLeft,
  ChevronRight,
  Clock,
} from 'lucide-react';

export const PlatformAuditLogsPage: React.FC = () => {
  const [logs, setLogs] = useState<AuditLogItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [size] = useState(20);
  const [totalPages, setTotalPages] = useState(1);
  const [totalCount, setTotalCount] = useState(0);

  // Filters
  const [siteCode, setSiteCode] = useState('');
  const [eventType, setEventType] = useState('');
  const [operator, setOperator] = useState('');

  // Toast
  const [toasts, setToasts] = useState<ToastMessage[]>([]);
  const addToast = (type: 'success' | 'warning' | 'error', text: string) => {
    const id = String(Date.now());
    setToasts(prev => [...prev, { id, type, text }]);
    setTimeout(() => {
      setToasts(prev => prev.filter(t => t.id !== id));
    }, 4000);
  };
  const dismissToast = (id: string) => {
    setToasts(prev => prev.filter(t => t.id !== id));
  };

  const fetchLogs = async (targetPage = page) => {
    setLoading(true);
    try {
      const resp = await adminApi.getAuditLogs({
        siteCode: siteCode.trim() || undefined,
        eventType: eventType.trim() || undefined,
        operatorUsername: operator.trim() || undefined,
        page: targetPage,
        size,
      });
      setLogs(resp.items);
      setTotalPages(resp.totalPages);
      setTotalCount(resp.total);
      setPage(resp.page);
    } catch (err: any) {
      addToast('error', err.message || '获取审计日志失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchLogs(0);
  }, [siteCode, eventType, operator]);

  const getEventBadgeClass = (type: string) => {
    if (type.includes('CREATE') || type.includes('PUBLISH') || type.includes('APPROVE')) {
      return 'bg-emerald-50 text-emerald-700 border-emerald-200';
    }
    if (type.includes('DELETE') || type.includes('DISABLE') || type.includes('REJECT')) {
      return 'bg-red-50 text-red-700 border-red-200';
    }
    if (type.includes('LOGIN') || type.includes('AUTH')) {
      return 'bg-blue-50 text-blue-700 border-blue-200';
    }
    return 'bg-amber-50 text-amber-700 border-amber-200';
  };

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={dismissToast} />

      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
            <FileText className="w-6 h-6 text-indigo-600" />
            跨站点安全审计日志
          </h1>
          <p className="text-sm text-gray-500 mt-1">
            记录全平台与各站点内关键操作、提审审批、安全配置变动历史。不可篡改，追溯可查。
          </p>
        </div>
        <div className="flex items-center gap-3">
          <button
            onClick={() => fetchLogs(page)}
            className="p-2 border border-gray-200 rounded-lg text-gray-600 hover:bg-gray-50"
            title="刷新"
          >
            <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          </button>
        </div>
      </div>

      {/* Filter Bar */}
      <div className="bg-white p-4 rounded-xl border border-gray-200 shadow-sm grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div>
          <label className="block text-xs font-medium text-gray-600 mb-1">站点标识 (Site Code)</label>
          <input
            type="text"
            placeholder="例如: huatian"
            value={siteCode}
            onChange={(e) => setSiteCode(e.target.value)}
            className="w-full px-3 py-1.5 text-sm border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>
        <div>
          <label className="block text-xs font-medium text-gray-600 mb-1">事件类型 (Event Type)</label>
          <input
            type="text"
            placeholder="例如: ARTICLE_APPROVED"
            value={eventType}
            onChange={(e) => setEventType(e.target.value)}
            className="w-full px-3 py-1.5 text-sm border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>
        <div>
          <label className="block text-xs font-medium text-gray-600 mb-1">操作员工 (Operator)</label>
          <input
            type="text"
            placeholder="例如: demo-admin"
            value={operator}
            onChange={(e) => setOperator(e.target.value)}
            className="w-full px-3 py-1.5 text-sm border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>
      </div>

      {/* Audit Log Table */}
      <div className="bg-white rounded-xl border border-gray-200 shadow-sm overflow-hidden">
        {loading ? (
          <div className="p-12 text-center text-gray-400">
            <RefreshCw className="w-8 h-8 animate-spin mx-auto mb-2 text-indigo-500" />
            加载审计日志中...
          </div>
        ) : logs.length === 0 ? (
          <div className="p-12 text-center text-gray-400">
            <FileText className="w-12 h-12 mx-auto mb-2 text-gray-300" />
            未查询到符合条件的审计日志
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-gray-50 text-gray-600 font-medium border-b border-gray-200">
                <tr>
                  <th className="py-3 px-4">日志 ID</th>
                  <th className="py-3 px-4">事件类型</th>
                  <th className="py-3 px-4">所属站点</th>
                  <th className="py-3 px-4">操作员 / 目标</th>
                  <th className="py-3 px-4">客户端 IP</th>
                  <th className="py-3 px-4">发生时间</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {logs.map((log) => (
                  <tr key={log.id} className="hover:bg-gray-50/80 transition-colors">
                    <td className="py-3 px-4 text-gray-400 font-mono text-xs">#{log.id}</td>
                    <td className="py-3 px-4">
                      <span
                        className={`inline-block px-2.5 py-0.5 rounded-full text-xs font-mono font-medium border ${getEventBadgeClass(
                          log.eventType
                        )}`}
                      >
                        {log.eventType}
                      </span>
                    </td>
                    <td className="py-3 px-4">
                      {log.siteCode ? (
                        <span className="font-mono text-xs px-2 py-0.5 bg-gray-100 text-gray-700 rounded">
                          {log.siteCode}
                        </span>
                      ) : (
                        <span className="text-xs text-gray-400 italic">平台全局</span>
                      )}
                    </td>
                    <td className="py-3 px-4">
                      <div className="flex items-center gap-1.5 font-medium text-gray-900 text-xs">
                        <User className="w-3.5 h-3.5 text-gray-400" />
                        <span>{log.operatorUsername}</span>
                        {log.subjectUsername && (
                          <span className="text-gray-400 font-normal">
                            &rarr; {log.subjectUsername}
                          </span>
                        )}
                      </div>
                    </td>
                    <td className="py-3 px-4 font-mono text-xs text-gray-500">{log.clientIp}</td>
                    <td className="py-3 px-4 text-xs font-mono text-gray-500">
                      <div className="flex items-center gap-1">
                        <Clock className="w-3.5 h-3.5 text-gray-400" />
                        {new Date(log.occurredAt).toLocaleString()}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* Pagination */}
        <div className="p-4 border-t border-gray-200 bg-gray-50 flex items-center justify-between text-xs text-gray-600">
          <div>
            共 <span className="font-semibold text-gray-900">{totalCount}</span> 条记录，当前第{' '}
            <span className="font-semibold text-gray-900">{page + 1}</span> / {Math.max(1, totalPages)} 页
          </div>
          <div className="flex items-center gap-2">
            <button
              onClick={() => fetchLogs(page - 1)}
              disabled={page <= 0}
              className="p-1.5 border border-gray-300 rounded hover:bg-white disabled:opacity-40 disabled:cursor-not-allowed"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            <button
              onClick={() => fetchLogs(page + 1)}
              disabled={page + 1 >= totalPages}
              className="p-1.5 border border-gray-300 rounded hover:bg-white disabled:opacity-40 disabled:cursor-not-allowed"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
