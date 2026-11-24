import React, { useState } from 'react';
import { StatusPill, statusTone } from '../../../components';
import type { TagItem } from '@/entities/tag';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import { Plus } from 'lucide-react';

interface TagsViewProps {
  tags: TagItem[];
  loading: boolean;
  canCreate: boolean;
  canManage: boolean;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  // 以下三个回调成功时返回 true，弹窗据此关闭
  onCreate: (name: string) => Promise<boolean>;
  onRename: (tag: TagItem, name: string) => Promise<boolean>;
  onMerge: (tag: TagItem, targetTagId: number) => Promise<boolean>;
  onDeactivate: (item: TagItem) => void;
  onDelete: (item: TagItem) => void;
}

export const TagsView: React.FC<TagsViewProps> = ({
  tags,
  loading,
  canCreate,
  canManage,
  toasts,
  onDismissToast,
  onCreate,
  onRename,
  onMerge,
  onDeactivate,
  onDelete,
}) => {
  // 弹窗状态
  const [createModal, setCreateModal] = useState(false);
  const [renameModal, setRenameModal] = useState<TagItem | null>(null);
  const [mergeModal, setMergeModal] = useState<TagItem | null>(null);
  const [tagName, setTagName] = useState('');
  const [targetTagId, setTargetTagId] = useState<number | undefined>(undefined);
  const [submitting, setSubmitting] = useState(false);

  // 新建标签
  const handleCreateTag = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!tagName.trim()) return;
    setSubmitting(true);
    const created = await onCreate(tagName);
    setSubmitting(false);
    if (created) {
      setCreateModal(false);
      setTagName('');
    }
  };

  // 重命名标签
  const handleRenameTag = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!renameModal || !tagName.trim()) return;
    setSubmitting(true);
    const renamed = await onRename(renameModal, tagName);
    setSubmitting(false);
    if (renamed) {
      setRenameModal(null);
      setTagName('');
    }
  };

  // 合并标签
  const handleMergeTag = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!mergeModal || !targetTagId) return;
    setSubmitting(true);
    const merged = await onMerge(mergeModal, targetTagId);
    setSubmitting(false);
    if (merged) setMergeModal(null);
  };

  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <PageHeader
        title="标签管理"
        description="开放词表，名称自动归一化；支持全局重命名、同义词合并，被引用的标签不可删除"
        actions={
          canCreate && (
            <button
              type="button"
              onClick={() => {
                setTagName('');
                setCreateModal(true);
              }}
              className={ui.btnPrimary}
            >
              <Plus className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              <span>新建标签</span>
            </button>
          )
        }
      />

      {/* 标签列表 */}
      <div className="overflow-visible bg-transparent md:overflow-hidden md:rounded-xl md:border md:border-border-subtle md:bg-surface md:shadow-e3">
        {loading ? (
          <div className={ui.empty}>正在加载标签</div>
        ) : tags.length === 0 ? (
          <div className={ui.empty}>暂无标签</div>
        ) : (
          <div className="overflow-visible md:overflow-x-auto">
            <table className="block w-full md:table">
              <thead className="hidden md:table-header-group">
                <tr>
                  <th className={ui.th}>标签名称</th>
                  <th className={ui.th}>归一化标识</th>
                  <th className={ui.th}>文章引用数</th>
                  <th className={ui.th}>状态</th>
                  <th className={`${ui.th} text-right`}>操作</th>
                </tr>
              </thead>
              <tbody className="grid gap-[var(--spacing-12)] md:table-row-group">
                {tags.map(item => (
                  <tr
                    key={item.id}
                    className={`${ui.tr} grid min-w-0 grid-cols-[minmax(0,1fr)_auto] gap-[var(--spacing-10)] rounded-lg border border-border-subtle bg-surface p-[var(--spacing-16)] shadow-e1 md:table-row md:rounded-none! md:border-0! md:bg-transparent! md:p-0! md:shadow-none!`}
                  >
                    <td className={`${ui.td} col-start-1 row-start-1 min-w-0 max-md:border-0! max-md:p-0! font-medium text-ink md:table-cell`}>
                      <span className="block text-md font-semibold leading-snug break-words">{item.name}</span>
                    </td>
                    <td className={`${ui.td} col-span-2 max-md:grid! max-md:grid-cols-[var(--spacing-80)_minmax(0,1fr)] max-md:items-baseline max-md:gap-x-[var(--spacing-12)] max-md:border-0! max-md:p-0! md:table-cell`}>
                      <span className="text-xs text-ink-tertiary md:hidden">归一化标识</span>
                      <span className="block min-w-0 break-words font-mono text-meta text-ink-tertiary">{item.normalizedName}</span>
                    </td>
                    <td className={`${ui.td} col-span-2 tabular-nums max-md:grid! max-md:grid-cols-[var(--spacing-80)_minmax(0,1fr)] max-md:items-baseline max-md:gap-x-[var(--spacing-12)] max-md:border-0! max-md:p-0! md:table-cell`}>
                      <span className="text-xs text-ink-tertiary md:hidden">文章引用</span>
                      <span className="text-sm text-ink-secondary">{item.referencedCount} 篇</span>
                    </td>
                    <td className={`${ui.td} col-start-2 row-start-1 justify-self-end max-md:border-0! max-md:p-0! md:table-cell`}>
                      <StatusPill
                        tone={statusTone[item.active ? 'active' : 'inactive']}
                        title={item.active ? '可用' : '已停用，不可选'}
                      >
                        {item.active ? '可用' : '已停用'}
                      </StatusPill>
                    </td>
                    <td className={`${ui.td} col-span-2 text-right whitespace-nowrap max-md:border-0! max-md:p-0! ${canManage ? '' : 'max-md:hidden'} md:table-cell`}>
                      {canManage && (
                        <div className="border-t border-border-subtle pt-[var(--spacing-10)] md:border-t-0 md:pt-0">
                          <div className="grid grid-flow-col auto-cols-fr gap-[var(--spacing-4)] md:inline-flex md:items-center">
                            <button
                              type="button"
                              onClick={() => {
                                setTagName(item.name);
                                setRenameModal(item);
                              }}
                              className={`${ui.btnGhost} ${ui.sm} min-w-0 w-full max-md:border-border-input! max-md:bg-raised! max-md:px-[var(--spacing-4)]! max-md:shadow-e1 md:w-auto md:border-transparent! md:bg-transparent! md:shadow-none!`}
                            >
                              重命名
                            </button>
                            <button
                              type="button"
                              onClick={() => {
                                setMergeModal(item);
                                setTargetTagId(undefined);
                              }}
                              className={`${ui.btnGhost} ${ui.sm} min-w-0 w-full max-md:border-border-input! max-md:bg-raised! max-md:px-[var(--spacing-4)]! max-md:shadow-e1 md:w-auto md:border-transparent! md:bg-transparent! md:shadow-none!`}
                            >
                              合并
                            </button>
                            {item.active && (
                              <button
                                type="button"
                                onClick={() => onDeactivate(item)}
                                className={`${ui.btnGhost} ${ui.sm} min-w-0 w-full max-md:border-border-input! max-md:bg-raised! max-md:px-[var(--spacing-4)]! max-md:shadow-e1 md:w-auto md:border-transparent! md:bg-transparent! md:shadow-none!`}
                              >
                                停用
                              </button>
                            )}
                            <button
                              type="button"
                              onClick={() => onDelete(item)}
                              className={`${ui.btnDangerGhost} ${ui.sm} min-w-0 w-full max-md:border-danger-border! max-md:bg-danger-surface! max-md:px-[var(--spacing-4)]! max-md:shadow-e1 md:w-auto md:border-transparent! md:bg-transparent! md:shadow-none!`}
                            >
                              删除
                            </button>
                          </div>
                        </div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* 新建标签弹窗 */}
      {createModal && (
        <div className={ui.overlay}>
          <div className={`${ui.dialog} max-w-sm p-[var(--spacing-24)]`} role="dialog" aria-modal="true" aria-labelledby="tag-create-title">
            <h3 id="tag-create-title" className={ui.cardTitle}>新建标签</h3>
            <form onSubmit={handleCreateTag} className="mt-[var(--spacing-16)] space-y-[var(--spacing-16)]">
              <div>
                <label htmlFor="tag-create-name" className={ui.label}>标签名称</label>
                <input
                  id="tag-create-name"
                  type="text"
                  required
                  placeholder="慢生活"
                  value={tagName}
                  onChange={e => setTagName(e.target.value)}
                  className={ui.input}
                />
              </div>
              <div className="flex items-center justify-end gap-[var(--spacing-8)] pt-[var(--spacing-8)]">
                <button type="button" onClick={() => setCreateModal(false)} className={ui.btnSecondary}>
                  取消
                </button>
                <button type="submit" disabled={submitting} className={ui.btnPrimary}>
                  创建
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* 重命名弹窗 */}
      {renameModal && (
        <div className={ui.overlay}>
          <div className={`${ui.dialog} max-w-sm p-[var(--spacing-24)]`} role="dialog" aria-modal="true" aria-labelledby="tag-rename-title">
            <h3 id="tag-rename-title" className={ui.cardTitle}>重命名标签：{renameModal.name}</h3>
            <p className={`${ui.hint} mt-[var(--spacing-6)]`}>修改后会同步到所有使用该标签的文章与草稿</p>
            <form onSubmit={handleRenameTag} className="mt-[var(--spacing-16)] space-y-[var(--spacing-16)]">
              <div>
                <label htmlFor="tag-rename-name" className={ui.label}>新名称</label>
                <input
                  id="tag-rename-name"
                  type="text"
                  required
                  value={tagName}
                  onChange={e => setTagName(e.target.value)}
                  className={ui.input}
                />
              </div>
              <div className="flex items-center justify-end gap-[var(--spacing-8)] pt-[var(--spacing-8)]">
                <button type="button" onClick={() => setRenameModal(null)} className={ui.btnSecondary}>
                  取消
                </button>
                <button type="submit" disabled={submitting} className={ui.btnPrimary}>
                  重命名
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* 合并标签弹窗 */}
      {mergeModal && (
        <div className={ui.overlay}>
          <div className={`${ui.dialog} max-w-md p-[var(--spacing-24)]`} role="dialog" aria-modal="true" aria-labelledby="tag-merge-title">
            <h3 id="tag-merge-title" className={ui.cardTitle}>合并标签：{mergeModal.name}</h3>
            <p className={`${ui.hint} mt-[var(--spacing-6)] leading-relaxed`}>
              将「{mergeModal.name}」的全部文章引用转移到目标标签，完成后原标签自动停用。
            </p>
            <form onSubmit={handleMergeTag} className="mt-[var(--spacing-16)] space-y-[var(--spacing-16)]">
              <div>
                <label htmlFor="tag-merge-target" className={ui.label}>目标标签</label>
                <select
                  id="tag-merge-target"
                  required
                  value={targetTagId || ''}
                  onChange={e => setTargetTagId(parseInt(e.target.value, 10))}
                  className={ui.input}
                >
                  <option value="">选择要保留的标签</option>
                  {tags
                    .filter(t => t.id !== mergeModal.id && t.active)
                    .map(t => (
                      <option key={t.id} value={t.id}>
                        {t.name}（{t.referencedCount} 篇引用）
                      </option>
                    ))}
                </select>
              </div>
              <div className="flex items-center justify-end gap-[var(--spacing-8)] pt-[var(--spacing-8)]">
                <button type="button" onClick={() => setMergeModal(null)} className={ui.btnSecondary}>
                  取消
                </button>
                <button type="submit" disabled={submitting || !targetTagId} className={ui.btnPrimary}>
                  合并
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
