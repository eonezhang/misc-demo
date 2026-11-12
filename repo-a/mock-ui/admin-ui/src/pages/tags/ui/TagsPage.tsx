import React, { useCallback } from 'react';
import { useSession } from '../../../entities/session';
import {
  useCreateTagMutation,
  useDeactivateTagMutation,
  useDeleteTagMutation,
  useGetTagsQuery,
  useMergeTagMutation,
  useRenameTagMutation,
  type TagItem,
} from '../../../entities/tag';
import { errorMessage, isApiError } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import { TagsView } from './TagsView';

const EMPTY_TAGS: TagItem[] = [];

export const TagsPage: React.FC = () => {
  const { currentSite, hasPermission } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();

  const { currentData: tags = EMPTY_TAGS, isFetching, error } = useGetTagsQuery(currentSite);
  const [createTag] = useCreateTagMutation();
  const [renameTag] = useRenameTagMutation();
  const [mergeTag] = useMergeTagMutation();
  const [deactivateTag] = useDeactivateTagMutation();
  const [deleteTag] = useDeleteTagMutation();
  useErrorToast(error, '加载标签词表失败', addToast);

  const handleCreate = useCallback(
    async (name: string) => {
      try {
        await createTag({ siteCode: currentSite, name: name.trim() }).unwrap();
        addToast('success', `标签 #${name} 创建成功`);
        return true;
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '创建标签失败'));
        return false;
      }
    },
    [currentSite, createTag, addToast]
  );

  const handleRename = useCallback(
    async (tag: TagItem, name: string) => {
      try {
        await renameTag({ siteCode: currentSite, tagId: tag.id, name: name.trim(), expectedVersion: tag.version }).unwrap();
        addToast('success', `标签已重命名为 #${name}，所有挂载文章已同步更新`);
        return true;
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '重命名失败'));
        return false;
      }
    },
    [currentSite, renameTag, addToast]
  );

  const handleMerge = useCallback(
    async (tag: TagItem, targetTagId: number) => {
      try {
        await mergeTag({ siteCode: currentSite, tagId: tag.id, targetTagId, expectedVersion: tag.version }).unwrap();
        addToast('success', `已将 #${tag.name} 的全部文章引用转移至目标标签，原标签已停用`);
        return true;
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '合并标签失败'));
        return false;
      }
    },
    [currentSite, mergeTag, addToast]
  );

  const handleDeactivate = useCallback(
    async (item: TagItem) => {
      if (!window.confirm(`确定要停用标签 #${item.name} 吗？停用后作者不可再选该标签，历史文章仍保留。`)) return;
      try {
        await deactivateTag({ siteCode: currentSite, tagId: item.id, expectedVersion: item.version }).unwrap();
        addToast('success', `标签 #${item.name} 已停用`);
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '停用失败'));
      }
    },
    [currentSite, deactivateTag, addToast]
  );

  const handleDelete = useCallback(
    async (item: TagItem) => {
      if (!window.confirm(`确定要彻底删除标签 #${item.name} 吗？`)) return;
      try {
        await deleteTag({ siteCode: currentSite, tagId: item.id }).unwrap();
        addToast('success', `标签已彻底删除`);
      } catch (err: unknown) {
        if (isApiError(err) && err.status === 409) {
          addToast('error', '删除被拒绝 (409)：该标签已被文章引用，系统严格禁止删除有引用的标签，请使用停用或合并功能！');
        } else {
          addToast('error', errorMessage(err, '删除失败'));
        }
      }
    },
    [currentSite, deleteTag, addToast]
  );

  return (
    <TagsView
      tags={tags}
      loading={isFetching && tags === EMPTY_TAGS}
      canCreate={hasPermission('tag:attach')}
      canManage={hasPermission('tag:rename')}
      toasts={toasts}
      onDismissToast={dismissToast}
      onCreate={handleCreate}
      onRename={handleRename}
      onMerge={handleMerge}
      onDeactivate={handleDeactivate}
      onDelete={handleDelete}
    />
  );
};
