import React, { useState } from 'react';
import type { ColumnItem, ColumnPayload } from '@/entities/column';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import { CornerDownRight, FolderTree, Pencil, Plus, Trash2, X } from 'lucide-react';

export interface ColumnSaveRequest {
  editing: ColumnItem | null;
  payload: ColumnPayload;
}

interface ColumnsViewProps {
  columns: ColumnItem[];
  loading: boolean;
  canManage: boolean;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  // 保存成功返回 true，弹窗据此关闭
  onSave: (request: ColumnSaveRequest) => Promise<boolean>;
  onDelete: (column: ColumnItem) => void;
}

const DisabledTag: React.FC = () => (
  <span className="inline-flex items-center h-[var(--spacing-24)] px-[var(--spacing-8)] rounded-md bg-danger-soft text-xs text-danger whitespace-nowrap">已停用</span>
);

interface RowActionsProps {
  column: ColumnItem;
  onEdit: (column: ColumnItem) => void;
  onDelete: (column: ColumnItem) => void;
}

const RowActions: React.FC<RowActionsProps> = ({ column, onEdit, onDelete }) => (
  <>
    <button
      type="button"
      onClick={() => onEdit(column)}
      className={`${ui.btnGhost} ${ui.iconSm}`}
      title="编辑"
      aria-label={`编辑 ${column.name}`}
    >
      <Pencil className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
    </button>
    <button
      type="button"
      onClick={() => onDelete(column)}
      className={`${ui.btnDangerGhost} ${ui.iconSm}`}
      title="删除"
      aria-label={`删除 ${column.name}`}
    >
      <Trash2 className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
    </button>
  </>
);

export const ColumnsView: React.FC<ColumnsViewProps> = ({
  columns,
  loading,
  canManage,
  toasts,
  onDismissToast,
  onSave,
  onDelete,
}) => {
  // 新建与编辑弹窗
  const [modalOpen, setModalOpen] = useState(false);
  const [editingCol, setEditingCol] = useState<ColumnItem | null>(null);
  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [parentCode, setParentCode] = useState('');
  const [sortOrder, setSortOrder] = useState(0);
  const [enabled, setEnabled] = useState(true);
  const [submitting, setSubmitting] = useState(false);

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
    const saved = await onSave({
      editing: editingCol,
      payload: {
        code: code.trim(),
        name: name.trim(),
        parentCode: parentCode || undefined,
        sortOrder,
        ...(editingCol ? { enabled } : {}),
      },
    });
    setSubmitting(false);
    if (saved) setModalOpen(false);
  };

  const parentColumns = columns.filter(c => !c.parentCode);

  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <PageHeader
        title="栏目管理"
        description="维护最多两层的栏目树，前台导航由此直接生成；停用栏目不影响其下已发布文章的阅读"
        actions={
          canManage && (
            <button type="button" onClick={() => handleOpenCreate()} className={ui.btnPrimary}>
              <Plus className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              <span>新建顶级栏目</span>
            </button>
          )
        }
      />

      {/* 栏目树 */}
      <div className={`${ui.card} overflow-hidden`}>
        {loading ? (
          <div className={ui.empty}>正在加载栏目</div>
        ) : columns.length === 0 ? (
          <div className={ui.empty}>暂无栏目，点击右上角新建</div>
        ) : (
          <ul>
            {parentColumns.map(parent => {
              const children = columns.filter(c => c.parentCode === parent.code);
              return (
                <li key={parent.id} className="px-[var(--spacing-20)] py-[var(--spacing-12)] border-b border-line last:border-b-0">
                  {/* 一级栏目 */}
                  <div className="flex items-center justify-between gap-[var(--spacing-16)] h-[var(--spacing-40)]">
                    <div className="flex items-center gap-[var(--spacing-12)] min-w-0">
                      <FolderTree className="w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0 text-fg-3" strokeWidth={1.5} />
                      <span className="text-sm font-medium text-fg truncate">{parent.name}</span>
                      <span className="font-mono text-meta text-fg-3">{parent.code}</span>
                      {!parent.enabled && <DisabledTag />}
                    </div>

                    <div className="flex items-center gap-[var(--spacing-4)] shrink-0">
                      <span className="text-meta text-fg-3 tabular-nums mr-[var(--spacing-8)]">排序 {parent.sortOrder}</span>
                      {canManage && (
                        <>
                          <button
                            type="button"
                            onClick={() => handleOpenCreate(parent)}
                            className={`${ui.btnGhost} ${ui.sm}`}
                          >
                            <Plus className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                            <span>子栏目</span>
                          </button>
                          <RowActions column={parent} onEdit={handleOpenEdit} onDelete={onDelete} />
                        </>
                      )}
                    </div>
                  </div>

                  {/* 二级栏目 */}
                  {children.length > 0 && (
                    <ul className="ml-[var(--spacing-8)] pl-[var(--spacing-20)] border-l border-line">
                      {children.map(child => (
                        <li key={child.id} className="flex items-center justify-between gap-[var(--spacing-16)] h-[var(--spacing-40)]">
                          <div className="flex items-center gap-[var(--spacing-12)] min-w-0">
                            <CornerDownRight className="w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0 text-fg-3" strokeWidth={1.5} />
                            <span className="text-sm text-fg truncate">{child.name}</span>
                            <span className="font-mono text-meta text-fg-3">{child.code}</span>
                            {!child.enabled && <DisabledTag />}
                          </div>

                          <div className="flex items-center gap-[var(--spacing-4)] shrink-0">
                            <span className="text-meta text-fg-3 tabular-nums mr-[var(--spacing-8)]">排序 {child.sortOrder}</span>
                            {canManage && <RowActions column={child} onEdit={handleOpenEdit} onDelete={onDelete} />}
                          </div>
                        </li>
                      ))}
                    </ul>
                  )}
                </li>
              );
            })}
          </ul>
        )}
      </div>

      {/* 新建/编辑弹窗 */}
      {modalOpen && (
        <div className={ui.overlay}>
          <div className={`${ui.dialog} max-w-md`} role="dialog" aria-modal="true" aria-labelledby="column-dialog-title">
            <div className="flex items-center justify-between gap-[var(--spacing-16)] px-[var(--spacing-24)] pt-[var(--spacing-20)] pb-[var(--spacing-16)]">
              <h3 id="column-dialog-title" className={ui.cardTitle}>
                {editingCol ? `编辑栏目：${editingCol.name}` : parentCode ? `在 ${parentCode} 下添加子栏目` : '新建顶级栏目'}
              </h3>
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                className={`${ui.btnGhost} ${ui.iconSm}`}
                aria-label="关闭"
              >
                <X className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="px-[var(--spacing-24)] pb-[var(--spacing-24)] space-y-[var(--spacing-16)]">
              <div>
                <label htmlFor="col-code" className={ui.label}>栏目编码</label>
                <input
                  id="col-code"
                  type="text"
                  required
                  placeholder="garden"
                  value={code}
                  onChange={e => setCode(e.target.value)}
                  className={`${ui.input} font-mono`}
                />
              </div>

              <div>
                <label htmlFor="col-name" className={ui.label}>栏目名称</label>
                <input
                  id="col-name"
                  type="text"
                  required
                  placeholder="花园时光"
                  value={name}
                  onChange={e => setName(e.target.value)}
                  className={ui.input}
                />
              </div>

              <div>
                <label htmlFor="col-sort" className={ui.label}>排序</label>
                <input
                  id="col-sort"
                  type="number"
                  value={sortOrder}
                  onChange={e => setSortOrder(parseInt(e.target.value, 10) || 0)}
                  className={`${ui.input} tabular-nums`}
                />
                <p className={`${ui.hint} mt-[var(--spacing-6)]`}>数字越小越靠前</p>
              </div>

              {editingCol && (
                <div className="flex items-start gap-[var(--spacing-8)]">
                  <input
                    type="checkbox"
                    id="col-enabled"
                    checked={enabled}
                    onChange={e => setEnabled(e.target.checked)}
                    className="mt-[var(--spacing-4)] accent-forest"
                  />
                  <label htmlFor="col-enabled" className="text-sm text-fg">
                    启用该栏目
                    <span className={`${ui.hint} block`}>停用后前台导航不显示，已发布文章仍可访问</span>
                  </label>
                </div>
              )}

              <div className="pt-[var(--spacing-8)] flex items-center justify-end gap-[var(--spacing-8)]">
                <button type="button" onClick={() => setModalOpen(false)} className={ui.btnSecondary}>
                  取消
                </button>
                <button type="submit" disabled={submitting} className={ui.btnPrimary}>
                  {submitting ? '保存中' : '保存'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
