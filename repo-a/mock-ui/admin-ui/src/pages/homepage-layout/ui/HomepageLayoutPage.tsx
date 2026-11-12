import React, { useCallback } from 'react';
import { useGetArticleQueueQuery, type AdminArticle } from '../../../entities/article';
import { useGetColumnsQuery, type ColumnItem } from '../../../entities/column';
import { useSession } from '../../../entities/session';
import { errorMessage, isApiError } from '../../../shared/api';
import { useToasts } from '../../../shared/ui';
import { useGetHomepageLayoutQuery, useUpdateHomepageLayoutMutation } from '../api/homepageLayoutApi';
import type { HomepageModuleType } from '../model/types';
import { useHomepageLayoutEditor } from '../model/useHomepageLayoutEditor';
import { HomepageLayoutView } from './HomepageLayoutView';

const EMPTY_COLUMNS: ColumnItem[] = [];
const EMPTY_ARTICLES: AdminArticle[] = [];

export const HomepageLayoutPage: React.FC = () => {
  const { currentSite, hasPermission } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();

  const layoutQuery = useGetHomepageLayoutQuery(currentSite);
  const columnsQuery = useGetColumnsQuery(currentSite);
  const articlesQuery = useGetArticleQueueQuery({ siteCode: currentSite, status: 'APPROVED', size: 50 });
  const [updateLayout, { isLoading: saving }] = useUpdateHomepageLayoutMutation();

  const editor = useHomepageLayoutEditor(layoutQuery.currentData);
  const columns = columnsQuery.currentData ?? EMPTY_COLUMNS;
  const publishedArticles = articlesQuery.currentData?.items ?? EMPTY_ARTICLES;
  const loading =
    (layoutQuery.isFetching && !layoutQuery.currentData) ||
    (columnsQuery.isFetching && !columnsQuery.currentData) ||
    (articlesQuery.isFetching && !articlesQuery.currentData);

  const { addModule, replace } = editor;
  const handleAddModule = useCallback(
    (type: HomepageModuleType) => addModule(type, columns[0]?.code || 'garden'),
    [addModule, columns]
  );

  const handleSave = useCallback(async () => {
    try {
      const updated = await updateLayout({
        siteCode: currentSite,
        expectedVersion: editor.version,
        modules: editor.modules,
      }).unwrap();
      replace(updated);
      addToast('success', `首页版式已成功保存 (版本已更新至 v${updated.version})！前台即刻生效。`);
    } catch (err: unknown) {
      if (isApiError(err) && err.status === 409) {
        addToast('error', '版本冲突 (409)：首页版式已被他人更新，请刷新重试！');
      } else {
        addToast('error', errorMessage(err, '保存版式失败'));
      }
    }
  }, [currentSite, updateLayout, editor.version, editor.modules, replace, addToast]);

  return (
    <HomepageLayoutView
      version={editor.version}
      modules={editor.modules}
      columns={columns}
      publishedArticles={publishedArticles}
      loading={loading}
      saving={saving}
      canManage={hasPermission('siteConfig:manage')}
      toasts={toasts}
      onDismissToast={dismissToast}
      onSave={handleSave}
      onMoveModule={editor.moveModule}
      onAddModule={handleAddModule}
      onRemoveModule={editor.removeModule}
      onUpdateModule={editor.updateModule}
      onToggleFeaturedArticle={editor.toggleFeaturedArticle}
      onToggleBanner={editor.toggleBanner}
    />
  );
};
