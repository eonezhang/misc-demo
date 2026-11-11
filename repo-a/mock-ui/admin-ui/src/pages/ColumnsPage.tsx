import React, { useEffect, useState, useCallback } from 'react';
import { useAuth } from '../context/AuthContext';
import { adminApi, AdminApiError } from '../api/client';
import { ColumnItem } from '../api/types';
import { ToastContainer, ToastMessage } from '../components/Toast';
import { FolderTree, Plus, Trash2, Edit2, X } from 'lucide-react';

export const ColumnsPage: React.FC = () => {
  const { currentSite, hasPermission } = useAuth();
  const [columns, setColumns] = useState<ColumnItem[]>([]);
  const [loading, setLoading] = useState(true);

  // 新建与编辑弹窗
  const [modalOpen, setModalOpen] = useState(false);
  const [editingCol, setEditingCol] = useState<ColumnItem | null>(null);
  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [parentCode, setParentCode] = useState('');
  const [sortOrder, setSortOrder] = useState(0);
  const [enabled, setEnabled] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const addToast = (type: 'success' | 'warning' | 'error', text: string) => {
    const id = String(Date.now());
    setToasts(prev => [...prev, { id, type, text }]);
    setTimeout(() => setToasts(t => t.filter(x => x.id !== id)), 4000);
  };

  const fetchColumns = useCallback(() => {
    setLoading(true);
    adminApi
      .getColumns(currentSite)
      .then(res => {
        setColumns(res);
        setLoading(false);
      })
      .catch(err => {
        addToast('error', (err as Error).message || '加载栏目失败');
        setLoading(false);
      });
  }, [currentSite]);

  useEffect(() => {
    fetchColumns();
  }, [fetchColumns]);

  const handleOpenCreate = (parent?: ColumnItem) => {
    setEditingCol(null);
    setCode('');
    setName('');
    setParentCode(parent ? parent.code : '');
    setSortOrder(0);
    setEnabled(true);
    setModalOpen(true);
  };

  const handleOpenEdit = (col: ColumnItem) => {
    setEditingCol(col);
    setCode(col.code);
    setName(col.name);
    setParentCode(col.parentCode || '');
    setSortOrder(col.sortOrder);
    setEnabled(col.enabled);
    setModalOpen(true);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!code.trim() || !name.trim()) return;

    setSubmitting(true);
    try {
      if (editingCol) {
        await adminApi.updateColumn(currentSite, editingCol.id, {
          expectedVersion: editingCol.version,
          code: code.trim(),
          name: name.trim(),
          parentCode: parentCode || undefined,
          sortOrder,
          enabled,
        });
        addToast('success', `栏目《${name}》已更新`);
      } else {
        await adminApi.createColumn(currentSite, {
          code: code.trim(),
          name: name.trim(),
          parentCode: parentCode || undefined,
          sortOrder,
        });
        addToast('success', `新栏目《${name}》创建成功`);
      }
      setModalOpen(false);
      fetchColumns();
    } catch (err: unknown) {
      addToast('error', (err as Error).message || '保存失败');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (col: ColumnItem) => {
    if (!window.confirm(`确定要删除栏目《${col.name}》吗？`)) return;
    try {
      await adminApi.deleteColumn(currentSite, col.id);
      addToast('success', `栏目已删除`);
      fetchColumns();
    } catch (err: unknown) {
      if (err instanceof AdminApiError && err.status === 409) {
        addToast('error', '删除被拒绝：该栏目下存在已发布文章，系统严格要求只能停用而不可物理删除！');
      } else {
        addToast('error', (err as Error).message || '删除失败');
      }
    }
  };

  const parentColumns = columns.filter(c => !c.parentCode);

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={id => setToasts(t => t.filter(x => x.id !== id))} />

      {/* 头部 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-[#e2ebd9] pb-6">
        <div>
          <p className="text-[11px] font-bold text-terracotta tracking-wider uppercase mb-1">
            Information Architecture / 站点信息架构
          </p>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
            栏目管理
          </h1>
          <p className="text-xs text-[#718573] mt-1">
            维护最多两层的栏目树。前台导航树由此直接生成；停用栏目不影响其下已发布文章阅读。
          </p>
        </div>

        {hasPermission('column:manage') && (
          <button
            type="button"
            onClick={() => handleOpenCreate()}
            className="inline-flex items-center gap-1.5 bg-forest hover:bg-forest-dark text-white px-4 py-2.5 rounded-xl text-xs font-semibold shadow transition-colors"
          >
            <Plus className="w-4 h-4" />
            <span>新建顶级栏目</span>
          </button>
        )}
      </div>

      {/* 栏目树结构列表 */}
      <div className="bg-white rounded-2xl border border-[#e1e9db] overflow-hidden shadow-sm">
        {loading ? (
          <div className="py-20 text-center text-xs text-[#738875]">正在加载栏目架构...</div>
        ) : columns.length === 0 ? (
          <div className="py-20 text-center text-xs text-[#718573]">
            暂无栏目，请点击上方按钮新建。
          </div>
        ) : (
          <div className="divide-y divide-[#edf2ea]">
            {parentColumns.map(parent => {
              const children = columns.filter(c => c.parentCode === parent.code);
              return (
                <div key={parent.id} className="p-4 sm:p-5 space-y-3">
                  {/* 一级父栏目 */}
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-3">
                      <FolderTree className="w-5 h-5 text-forest" />
                      <div>
                        <div className="flex items-center gap-2">
                          <span className="font-serif font-bold text-sm text-ink">{parent.name}</span>
                          <span className="text-[10px] font-mono bg-[#f0f4ec] text-[#5d7360] px-2 py-0.5 rounded">
                            {parent.code}
                          </span>
                          {!parent.enabled && (
                            <span className="text-[10px] bg-red-50 text-red-700 px-1.5 py-0.5 rounded font-bold">
                              已停用
                            </span>
                          )}
                        </div>
                        <span className="text-[11px] text-[#869988]">排序值: {parent.sortOrder}</span>
                      </div>
                    </div>

                    <div className="flex items-center gap-2">
                      {hasPermission('column:manage') && (
                        <>
                          <button
                            type="button"
                            onClick={() => handleOpenCreate(parent)}
                            className="text-xs text-forest hover:underline font-semibold"
                          >
                            + 子栏目
                          </button>
                          <button
                            type="button"
                            onClick={() => handleOpenEdit(parent)}
                            className="p-1 text-[#6e8571] hover:text-ink"
                            title="编辑"
                          >
                            <Edit2 className="w-3.5 h-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => handleDelete(parent)}
                            className="p-1 text-red-600 hover:text-red-800"
                            title="删除"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        </>
                      )}
                    </div>
                  </div>

                  {/* 二级子栏目列表 */}
                  {children.length > 0 && (
                    <div className="pl-6 sm:pl-8 space-y-2 border-l-2 border-[#e7eee4] ml-2.5">
                      {children.map(child => (
                        <div
                          key={child.id}
                          className="flex items-center justify-between p-2.5 rounded-xl bg-[#fafbf9] border border-[#e8efe5]"
                        >
                          <div className="flex items-center gap-2">
                            <span className="text-xs font-semibold text-ink">{child.name}</span>
                            <span className="text-[10px] font-mono text-[#829984]">({child.code})</span>
                            <span className="text-[10px] text-[#8ea08f]">排序: {child.sortOrder}</span>
                            {!child.enabled && (
                              <span className="text-[9px] bg-red-50 text-red-700 px-1.5 py-0.5 rounded font-bold">
                                已停用
                              </span>
                            )}
                          </div>

                          {hasPermission('column:manage') && (
                            <div className="flex items-center gap-2">
                              <button
                                type="button"
                                onClick={() => handleOpenEdit(child)}
                                className="p-1 text-[#6e8571] hover:text-ink"
                              >
                                <Edit2 className="w-3.5 h-3.5" />
                              </button>
                              <button
                                type="button"
                                onClick={() => handleDelete(child)}
                                className="p-1 text-red-600 hover:text-red-800"
                              >
                                <Trash2 className="w-3.5 h-3.5" />
                              </button>
                            </div>
                          )}
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* 新建/编辑弹窗 */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
          <div className="bg-white rounded-2xl shadow-xl max-w-md w-full border border-[#dce5d8] overflow-hidden">
            <div className="p-4 px-6 border-b border-[#e5ece0] flex items-center justify-between bg-[#f8faf6]">
              <h3 className="font-bold text-sm text-ink font-serif">
                {editingCol ? `编辑栏目: ${editingCol.name}` : parentCode ? `在 ${parentCode} 下添加子栏目` : '新建顶级栏目'}
              </h3>
              <button type="button" onClick={() => setModalOpen(false)} className="text-[#869988] hover:text-ink">
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="p-6 space-y-4 text-xs">
              <div>
                <label className="block font-semibold text-[#48614c] mb-1">栏目标识码 (Code) *</label>
                <input
                  type="text"
                  required
                  placeholder="例如: garden"
                  value={code}
                  onChange={e => setCode(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none font-mono"
                />
              </div>

              <div>
                <label className="block font-semibold text-[#48614c] mb-1">栏目名称 (Name) *</label>
                <input
                  type="text"
                  required
                  placeholder="例如: 花园时光"
                  value={name}
                  onChange={e => setName(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none"
                />
              </div>

              <div>
                <label className="block font-semibold text-[#48614c] mb-1">排序优先级 (数字越小排越前)</label>
                <input
                  type="number"
                  value={sortOrder}
                  onChange={e => setSortOrder(parseInt(e.target.value, 10) || 0)}
                  className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none"
                />
              </div>

              {editingCol && (
                <div className="flex items-center gap-2 pt-2">
                  <input
                    type="checkbox"
                    id="col-enabled"
                    checked={enabled}
                    onChange={e => setEnabled(e.target.checked)}
                    className="accent-forest"
                  />
                  <label htmlFor="col-enabled" className="text-xs text-ink font-medium">启用该栏目（停用后前台导航不显示，但已发文章可访问）</label>
                </div>
              )}

              <div className="pt-4 flex items-center justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="px-4 py-2 rounded-xl border border-[#d6e0d3] text-[#6d8270]"
                >
                  取消
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="px-5 py-2 rounded-xl bg-forest hover:bg-forest-dark text-white font-semibold shadow disabled:opacity-50"
                >
                  {submitting ? '保存中...' : '确认保存'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
