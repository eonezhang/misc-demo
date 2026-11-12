import React, { useState } from 'react';
import type { TagItem } from '../../../entities/tag';
import { ToastContainer, type ToastMessage } from '../../../shared/ui';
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
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      {/* 头部 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-[#e2ebd9] pb-6">
        <div>
          <p className="text-[11px] font-bold text-terracotta tracking-wider uppercase mb-1">
            Taxonomy & Tags / 标签治理中心
          </p>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
            标签词表管理
          </h1>
          <p className="text-xs text-[#718573] mt-1">
            开放词表自动归一化；支持重命名全局同步、同义词合并转移，以及引用完整性物理删除保护。
          </p>
        </div>

        {canCreate && (
          <button
            type="button"
            onClick={() => {
              setTagName('');
              setCreateModal(true);
            }}
            className="inline-flex items-center gap-1.5 bg-forest hover:bg-forest-dark text-white px-4 py-2.5 rounded-xl text-xs font-semibold shadow transition-colors"
          >
            <Plus className="w-4 h-4" />
            <span>新建标签</span>
          </button>
        )}
      </div>

      {/* 标签列表 */}
      <div className="bg-white rounded-2xl border border-[#e1e9db] overflow-hidden shadow-sm">
        {loading ? (
          <div className="py-20 text-center text-xs text-[#738875]">正在加载标签词表...</div>
        ) : tags.length === 0 ? (
          <div className="py-20 text-center text-xs text-[#718573]">词表中暂无标签。</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs text-ink">
              <thead className="bg-[#f7f9f5] border-b border-[#e5ece2] text-[#6e8271] font-semibold">
                <tr>
                  <th className="py-3 px-4">标签名称</th>
                  <th className="py-3 px-4">归一化标识</th>
                  <th className="py-3 px-4">文章引用数</th>
                  <th className="py-3 px-4">状态</th>
                  <th className="py-3 px-4 text-right">操作</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#edf2ea]">
                {tags.map(item => (
                  <tr key={item.id} className="hover:bg-[#fafbf9]">
                    <td className="py-3.5 px-4 font-semibold text-ink">
                      #{item.name}
                    </td>
                    <td className="py-3.5 px-4 font-mono text-[11px] text-[#869988]">
                      {item.normalizedName}
                    </td>
                    <td className="py-3.5 px-4">
                      <span className="font-mono bg-[#f0f4ec] text-[#4d6950] px-2 py-0.5 rounded-full font-bold">
                        {item.referencedCount} 篇
                      </span>
                    </td>
                    <td className="py-3.5 px-4">
                      {item.active ? (
                        <span className="text-[10px] text-forest font-bold bg-[#edf5ec] px-2 py-0.5 rounded-full">
                          正常可用
                        </span>
                      ) : (
                        <span className="text-[10px] text-red-700 font-bold bg-red-50 px-2 py-0.5 rounded-full">
                          已停用 (不可选)
                        </span>
                      )}
                    </td>
                    <td className="py-3.5 px-4 text-right space-x-2">
                      {canManage && (
                        <>
                          <button
                            type="button"
                            onClick={() => {
                              setTagName(item.name);
                              setRenameModal(item);
                            }}
                            className="text-forest hover:underline font-semibold"
                          >
                            重命名
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setMergeModal(item);
                              setTargetTagId(undefined);
                            }}
                            className="text-[#2b5aa0] hover:underline font-semibold"
                          >
                            合并到...
                          </button>
                          {item.active && (
                            <button
                              type="button"
                              onClick={() => onDeactivate(item)}
                              className="text-amber-700 hover:underline font-semibold"
                            >
                              停用
                            </button>
                          )}
                          <button
                            type="button"
                            onClick={() => onDelete(item)}
                            className="text-red-600 hover:underline font-semibold"
                          >
                            删除
                          </button>
                        </>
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
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
          <div className="bg-white rounded-2xl shadow-xl max-w-sm w-full p-6 border border-[#dce5d8] space-y-4 text-xs">
            <h3 className="font-bold text-sm text-ink font-serif">新建标签词条</h3>
            <form onSubmit={handleCreateTag} className="space-y-3">
              <div>
                <label className="block font-semibold text-[#48614c] mb-1">标签名称</label>
                <input
                  type="text"
                  required
                  placeholder="例如: 慢生活"
                  value={tagName}
                  onChange={e => setTagName(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none"
                />
              </div>
              <div className="flex items-center justify-end gap-2 pt-2">
                <button type="button" onClick={() => setCreateModal(false)} className="px-3 py-1.5 border rounded-lg">
                  取消
                </button>
                <button type="submit" disabled={submitting} className="px-4 py-1.5 bg-forest text-white rounded-lg font-semibold">
                  创建
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* 重命名弹窗 */}
      {renameModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
          <div className="bg-white rounded-2xl shadow-xl max-w-sm w-full p-6 border border-[#dce5d8] space-y-4 text-xs">
            <h3 className="font-bold text-sm text-ink font-serif">重命名标签 #{renameModal.name}</h3>
            <p className="text-[#728574] text-[11px]">修改后将即时反映到所有已挂载该标签的历史文章与草稿上。</p>
            <form onSubmit={handleRenameTag} className="space-y-3">
              <div>
                <label className="block font-semibold text-[#48614c] mb-1">新标签名称</label>
                <input
                  type="text"
                  required
                  value={tagName}
                  onChange={e => setTagName(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none"
                />
              </div>
              <div className="flex items-center justify-end gap-2 pt-2">
                <button type="button" onClick={() => setRenameModal(null)} className="px-3 py-1.5 border rounded-lg">
                  取消
                </button>
                <button type="submit" disabled={submitting} className="px-4 py-1.5 bg-forest text-white rounded-lg font-semibold">
                  确认重命名
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* 合并标签弹窗 */}
      {mergeModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
          <div className="bg-white rounded-2xl shadow-xl max-w-md w-full p-6 border border-[#dce5d8] space-y-4 text-xs">
            <h3 className="font-bold text-sm text-ink font-serif">合并标签: #{mergeModal.name}</h3>
            <p className="text-[#728574] text-[11px] leading-relaxed">
              把 #{mergeModal.name} 的全部文章引用转移至目标标签，合并完成后原标签将自动停用，避免重复词表滋生。
            </p>
            <form onSubmit={handleMergeTag} className="space-y-3">
              <div>
                <label className="block font-semibold text-[#48614c] mb-1">选择目标保留标签</label>
                <select
                  required
                  value={targetTagId || ''}
                  onChange={e => setTargetTagId(parseInt(e.target.value, 10))}
                  className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none"
                >
                  <option value="">-- 请选择目标标签 --</option>
                  {tags
                    .filter(t => t.id !== mergeModal.id && t.active)
                    .map(t => (
                      <option key={t.id} value={t.id}>
                        #{t.name} (已有 {t.referencedCount} 篇引用)
                      </option>
                    ))}
                </select>
              </div>
              <div className="flex items-center justify-end gap-2 pt-2">
                <button type="button" onClick={() => setMergeModal(null)} className="px-3 py-1.5 border rounded-lg">
                  取消
                </button>
                <button type="submit" disabled={submitting || !targetTagId} className="px-4 py-1.5 bg-[#2b5aa0] text-white rounded-lg font-semibold disabled:opacity-50">
                  确认合并转移
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
