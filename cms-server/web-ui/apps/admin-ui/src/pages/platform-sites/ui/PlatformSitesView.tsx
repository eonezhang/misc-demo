import React, { useState } from 'react';
import { formatDateTime } from '@/shared/lib';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import type { CreateSiteInput, PlatformSite } from '../model/types';
import { Globe2, Plus, ExternalLink } from 'lucide-react';

interface PlatformSitesViewProps {
  sites: PlatformSite[];
  loading: boolean;
  isSuperAdmin: boolean;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  // 成功返回 true，弹窗据此关闭并清空表单
  onCreateSite: (input: CreateSiteInput) => Promise<boolean>;
  onToggleSite: (site: PlatformSite) => void;
}

export const PlatformSitesView: React.FC<PlatformSitesViewProps> = ({
  sites,
  loading,
  isSuperAdmin,
  toasts,
  onDismissToast,
  onCreateSite,
  onToggleSite,
}) => {
  // 新建站点弹窗
  const [modalOpen, setModalOpen] = useState(false);
  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleCreateSite = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!code.trim() || !name.trim()) return;
    setSubmitting(true);
    const created = await onCreateSite({ code, name });
    setSubmitting(false);
    if (created) {
      setModalOpen(false);
      setCode('');
      setName('');
    }
  };

  if (!isSuperAdmin) {
    return <div className={ui.noticeDanger}>无权访问：仅平台超级管理员可执行站点治理</div>;
  }

  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <PageHeader
        title="多站点治理中心"
        description="创建新站点只需站点标识与名称；站点不做物理删除，仅支持启停"
        actions={
          <button type="button" onClick={() => setModalOpen(true)} className={ui.btnPrimary}>
            <Plus className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
            <span>创建新站点</span>
          </button>
        }
      />

      {/* 站点表格 */}
      <div className={`${ui.card} overflow-hidden`}>
        {loading ? (
          <div className={ui.empty}>正在加载站点列表</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left">
              <thead>
                <tr>
                  <th className={ui.th}>站点名称</th>
                  <th className={ui.th}>站点标识</th>
                  <th className={ui.th}>运行状态</th>
                  <th className={ui.th}>创建时间</th>
                  <th className={`${ui.th} text-right`}>操作</th>
                </tr>
              </thead>
              <tbody className="[&>tr:last-child>td]:border-b-0">
                {sites.map(site => (
                  <tr key={site.code} className={ui.tr}>
                    <td className={ui.td}>
                      <div className="flex items-center gap-[var(--spacing-8)]">
                        <Globe2 className="w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0 text-fg-3" strokeWidth={1.5} />
                        <span className="font-medium text-fg">{site.name}</span>
                      </div>
                    </td>
                    <td className={`${ui.td} font-mono`}>{site.code}</td>
                    <td className={ui.td}>
                      <span className="inline-flex items-center gap-[var(--spacing-8)]">
                        <span
                          aria-hidden
                          className={`w-[var(--spacing-6)] h-[var(--spacing-6)] rounded-full ${site.enabled ? 'bg-forest' : 'bg-fg-3'}`}
                        />
                        <span className={site.enabled ? 'text-fg' : 'text-fg-3'}>
                          {site.enabled ? '正常运行' : '已停用'}
                        </span>
                      </span>
                    </td>
                    <td className={`${ui.td} tabular-nums whitespace-nowrap`}>{formatDateTime(site.createdAt)}</td>
                    <td className={ui.td}>
                      <div className="flex items-center justify-end gap-[var(--spacing-4)]">
                        <a
                          href={`http://localhost:5173/?site=${encodeURIComponent(site.code)}`}
                          target="_blank"
                          rel="noreferrer"
                          className={`${ui.btnGhost} ${ui.sm}`}
                        >
                          <span>前台</span>
                          <ExternalLink className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                        </a>
                        <button
                          type="button"
                          onClick={() => onToggleSite(site)}
                          className={`${site.enabled ? ui.btnDangerGhost : ui.btnSecondary} ${ui.sm}`}
                        >
                          {site.enabled ? '停用站点' : '恢复启用'}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* 新建站点弹窗 */}
      {modalOpen && (
        <div className={ui.overlay}>
          <div className={`${ui.dialog} max-w-md! p-[var(--spacing-24)]`} role="dialog" aria-modal="true" aria-labelledby="create-site-title">
            <h2 id="create-site-title" className="font-serif text-lg font-semibold text-fg">创建新站点</h2>
            <p className={`${ui.hint} mt-[var(--spacing-4)]`}>只需填写站点标识与名称即可先占地盘，配置项可稍后在站点设置中补充</p>
            <form onSubmit={handleCreateSite} className="mt-[var(--spacing-24)] space-y-[var(--spacing-16)]">
              <div>
                <label htmlFor="create-site-code" className={ui.label}>
                  站点标识（全平台唯一）<span className="text-danger">*</span>
                </label>
                <input
                  id="create-site-code"
                  type="text"
                  required
                  placeholder="例如 tech-insider"
                  value={code}
                  onChange={e => setCode(e.target.value)}
                  className={`${ui.input} font-mono`}
                />
              </div>
              <div>
                <label htmlFor="create-site-name" className={ui.label}>
                  站点名称<span className="text-danger">*</span>
                </label>
                <input
                  id="create-site-name"
                  type="text"
                  required
                  placeholder="例如 科技观察周刊"
                  value={name}
                  onChange={e => setName(e.target.value)}
                  className={ui.input}
                />
              </div>
              <div className="flex items-center justify-end gap-[var(--spacing-8)] pt-[var(--spacing-8)]">
                <button type="button" onClick={() => setModalOpen(false)} className={ui.btnSecondary}>
                  取消
                </button>
                <button type="submit" disabled={submitting} className={ui.btnPrimary}>
                  {submitting ? '创建中' : '确认创建'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
