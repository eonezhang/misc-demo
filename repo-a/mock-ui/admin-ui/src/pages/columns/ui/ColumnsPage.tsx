import React, { useCallback } from 'react';
import {
  useCreateColumnMutation,
  useDeleteColumnMutation,
  useGetColumnsQuery,
  useUpdateColumnMutation,
  type ColumnItem,
} from '../../../entities/column';
import { useSession } from '../../../entities/session';
import { errorMessage, isApiError } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import { ColumnsView, type ColumnSaveRequest } from './ColumnsView';

const EMPTY_COLUMNS: ColumnItem[] = [];

export const ColumnsPage: React.FC = () => {
  const { currentSite, hasPermission } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();

  const { currentData: columns = EMPTY_COLUMNS, isFetching, error } = useGetColumnsQuery(currentSite);
  const [createColumn] = useCreateColumnMutation();
  const [updateColumn] = useUpdateColumnMutation();
  const [deleteColumn] = useDeleteColumnMutation();
  useErrorToast(error, '加载栏目失败', addToast);

  const handleSave = useCallback(
    async ({ editing, payload }: ColumnSaveRequest) => {
      try {
        if (editing) {
          await updateColumn({
            siteCode: currentSite,
            columnId: editing.id,
            payload: { ...payload, expectedVersion: editing.version },
          }).unwrap();
          addToast('success', `栏目《${payload.name}》已更新`);
        } else {
          await createColumn({ siteCode: currentSite, payload }).unwrap();
          addToast('success', `新栏目《${payload.name}》创建成功`);
        }
        return true;
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '保存失败'));
        return false;
      }
    },
    [currentSite, createColumn, updateColumn, addToast]
  );

  const handleDelete = useCallback(
    async (column: ColumnItem) => {
      if (!window.confirm(`确定要删除栏目《${column.name}》吗？`)) return;
      try {
        await deleteColumn({ siteCode: currentSite, columnId: column.id }).unwrap();
        addToast('success', '栏目已删除');
      } catch (err: unknown) {
        if (isApiError(err) && err.status === 409) {
          addToast('error', '删除被拒绝：该栏目下存在已发布文章，系统严格要求只能停用而不可物理删除！');
        } else {
          addToast('error', errorMessage(err, '删除失败'));
        }
      }
    },
    [currentSite, deleteColumn, addToast]
  );

  return (
    <ColumnsView
      columns={columns}
      loading={isFetching && columns === EMPTY_COLUMNS}
      canManage={hasPermission('column:manage')}
      toasts={toasts}
      onDismissToast={dismissToast}
      onSave={handleSave}
      onDelete={handleDelete}
    />
  );
};
