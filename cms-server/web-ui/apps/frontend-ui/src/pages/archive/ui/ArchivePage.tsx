import React, { useEffect } from 'react';
import { useGetArticlesQuery } from '../../../entities/article';
import { toPortalArticles } from '../../../entities/content';
import { findColumnName, useCurrentSite } from '../../../entities/site';
import { errorMessage } from '../../../shared/api';
import { LoadingState, StatePanel } from '../../../shared/ui';
import { clampArticleListPage } from '../../articles/model/articleListParams';
import { useArticleListParams } from '../../articles/model/useArticleListParams';
import { ArchiveView } from './ArchiveView';

const PAGE_SIZE = 12;

export const ArchivePage: React.FC = () => {
  const { siteCode, navigation } = useCurrentSite();
  const { params, setParam } = useArticleListParams();
  const sortOrder = params.sort === 'publishedAt' ? 'asc' : 'desc';
  const { currentData, isFetching, isError, error, refetch } = useGetArticlesQuery({
    siteCode,
    sort: sortOrder === 'asc' ? 'publishedAt' : '-publishedAt',
    page: params.page,
    size: PAGE_SIZE,
  });

  useEffect(() => {
    if (!currentData) return;
    const validPage = clampArticleListPage(params.page, currentData.totalPages);
    if (validPage !== params.page) setParam('page', String(validPage));
  }, [currentData, params.page, setParam]);

  if (isFetching && !currentData) return <LoadingState message="正在整理文章归档..." />;
  if (isError && !currentData) {
    return (
      <div className="shell py-[var(--spacing-48)]">
        <StatePanel tone="danger" title="归档加载失败" description={errorMessage(error, '无法读取已发布文章')} action={<button type="button" onClick={refetch}>重试</button>} />
      </div>
    );
  }

  return (
    <ArchiveView
      articles={toPortalArticles(currentData?.items ?? [], code => findColumnName(navigation, code))}
      total={currentData?.total ?? 0}
      page={currentData?.page ?? params.page}
      totalPages={currentData?.totalPages ?? 0}
      sortOrder={sortOrder}
      loading={isFetching}
      onSortChange={value => setParam('sort', value === 'asc' ? 'publishedAt' : '-publishedAt')}
      onPageChange={page => setParam('page', String(page))}
    />
  );
};
