import React, { useCallback, useState } from 'react';
import {
  useDeleteMediaMutation,
  useGetMediaQuery,
  useUploadMediaMutation,
  type MediaItem,
  type MediaType,
} from '../../../entities/media';
import { useSession } from '../../../entities/session';
import { errorMessage, isApiError, type PageResponse } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import { MediaLibraryView } from './MediaLibraryView';

const PAGE_SIZE = 24;

const EMPTY_PAGE: PageResponse<MediaItem> = {
  items: [],
  total: 0,
  page: 0,
  size: PAGE_SIZE,
  totalPages: 0,
};

export const MediaLibraryPage: React.FC = () => {
  const { currentSite, hasPermission } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();

  // 筛选参数
  const [type, setType] = useState<string>('');
  const [searchQuery, setSearchQuery] = useState('');
  const [page, setPage] = useState(0);

  const { currentData, isFetching, error } = useGetMediaQuery({
    siteCode: currentSite,
    type: (type || undefined) as MediaType | undefined,
    q: searchQuery || undefined,
    page,
    size: PAGE_SIZE,
    sort: '-createdAt',
  });
  const [uploadMedia, { isLoading: uploading }] = useUploadMediaMutation();
  const [deleteMedia] = useDeleteMediaMutation();
  useErrorToast(error, '加载媒体库失败', addToast);

  const handleTypeChange = useCallback((value: string) => {
    setType(value);
    setPage(0);
  }, []);

  const handleUpload = useCallback(
    async (file: File) => {
      // 前端初筛校验
      if (file.type.startsWith('image/') && file.size > 10 * 1024 * 1024) {
        addToast('warning', '图片大小不能超过 10MB');
        return false;
      }
      if ((file.type.startsWith('video/') || file.type.startsWith('audio/')) && file.size > 200 * 1024 * 1024) {
        addToast('warning', '音视频大小不能超过 200MB');
        return false;
      }

      try {
        await uploadMedia({ siteCode: currentSite, file }).unwrap();
        addToast('success', `文件《${file.name}》上传成功并已同步生成缩略图！`);
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '上传失败'));
      }
      return true;
    },
    [currentSite, uploadMedia, addToast]
  );

  const handleDelete = useCallback(
    async (item: MediaItem) => {
      if (!window.confirm(`确定要删除媒体素材《${item.originalFilename}》吗？`)) return;
      try {
        await deleteMedia({ siteCode: currentSite, mediaId: item.id }).unwrap();
        addToast('success', '媒体删除成功');
      } catch (err: unknown) {
        if (isApiError(err) && err.status === 409) {
          addToast('error', `删除被拒绝 (409)：该媒体已被草稿或线上文章引用，系统严格执行引用保护！`);
        } else {
          addToast('error', errorMessage(err, '删除失败'));
        }
      }
    },
    [currentSite, deleteMedia, addToast]
  );

  const handleCopySnippet = useCallback(
    (item: MediaItem) => {
      const snippet = item.type === 'IMAGE'
        ? `![${item.originalFilename}](media://${item.id})`
        : item.type === 'VIDEO'
        ? `:::video{${item.id}}:::`
        : `:::audio{${item.id}}:::`;
      navigator.clipboard.writeText(snippet);
      addToast('success', `已复制语法: ${snippet}`);
    },
    [addToast]
  );

  return (
    <MediaLibraryView
      data={currentData ?? EMPTY_PAGE}
      loading={isFetching && !currentData}
      canUpload={hasPermission('media:upload')}
      canDelete={hasPermission('media:delete')}
      uploading={uploading}
      type={type}
      searchQuery={searchQuery}
      page={page}
      toasts={toasts}
      onDismissToast={dismissToast}
      onTypeChange={handleTypeChange}
      onSearchQueryChange={setSearchQuery}
      onPageChange={setPage}
      onUpload={handleUpload}
      onDelete={handleDelete}
      onCopySnippet={handleCopySnippet}
    />
  );
};
