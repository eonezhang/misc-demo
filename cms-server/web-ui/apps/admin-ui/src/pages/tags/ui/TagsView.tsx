import React, { useState } from 'react';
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
      <div className={`${ui.card} overflow-hidden`}>
        {loading ? (
          <div className={ui.empty}>正在加载标签</div>
        ) : tags.length === 0 ? (
          <div className={ui.empty}>暂无标签</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead>
                <tr>
                  <th className={ui.th}>标签名称</th>
                  <th className={ui.th}>归一化标识</th>
                  <th className={ui.th}>文章引用数</th>
                  <th className={ui.th}>状态</th>
                  <th className={`${ui.th} text-right`}>操作</th>
                </tr>
              </thead>
              <tbody>
                {tags.map(item => (
                  <tr key={item.id} className={ui.tr}>
                    <td className={`${ui.td} font-medium text-fg`}>{item.name}</td>
                    <td className={ui.td}>
                      <span className="font-mono text-meta text-fg-3">{item.normalizedName}</span>
                    </td>
                    <td className={`${ui.td} tabular-nums`}>{item.referencedCount} 篇</td>
                    <td className={ui.td}>
                      {item.active ? (
                        <span className="inline-flex items-center gap-[var(--spacing-8)] text-fg-2">
                          <span aria-hidden className="w-[var(--spacing-6)] h-[var(--spacing-6)] rounded-full bg-forest" />
                          可用
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-[var(--spacing-8)] text-fg-3">
                          <span aria-hidden className="w-[var(--spacing-6)] h-[var(--spacing-6)] rounded-full bg-fg-3" />
                          已停用，不可选
                        </span>
                      )}
                    </td>
                    <td className={`${ui.td} text-right whitespace-nowrap`}>
                      {canManage && (
                        <div className="inline-flex items-center gap-[var(--spacing-4)]">
                          <button
                            type="button"
                            onClick={() => {
                              setTagName(item.name);
                              setRenameModal(item);
                            }}
                            className={`${ui.btnGhost} ${ui.sm}`}
                          >
                            重命名
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setMergeModal(item);
                              setTargetTagId(undefined);
                            }}
                            className={`${ui.btnGhost} ${ui.sm}`}
                          >
                            合并
                          </button>
                          {item.active && (
                            <button
                              type="button"
                              onClick={() => onDeactivate(item)}
                              className={`${ui.btnGhost} ${ui.sm}`}
                            >
                              停用
                            </button>
                          )}
                          <button
                            type="button"
                            onClick={() => onDelete(item)}
                            className={`${ui.btnDangerGhost} ${ui.sm}`}
                          >
                            删除
                          </button>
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
