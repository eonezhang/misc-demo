import React, { useMemo } from 'react';
import { useGetArticlesQuery } from '../../../entities/article';
import { findColumnName, flattenColumns, useCurrentSite } from '../../../entities/site';
import { errorMessage } from '../../../shared/api';
import { useArticleListParams } from '../model/useArticleListParams';
import { ArticlesView } from './ArticlesView';

const PAGE_SIZE = 9;

export const ArticlesPage: React.FC = () => {
  const { siteCode, navigation } = useCurrentSite();
  const { params, setParam, resetFilters } = useArticleListParams();

  const { data, isFetching, isError, error, refetch } = useGetArticlesQuery({
    siteCode,
    columnCode: params.columnCode || undefined,
    tagSlug: params.tagSlug || undefined,
    q: params.q || undefined,
    sort: params.sort,
    page: params.page,
    size: PAGE_SIZE,
  });

  const columns = useMemo(() => flattenColumns(navigation), [navigation]);
  const activeColumnName = useMemo(
    () => findColumnName(navigation, params.columnCode),
    [navigation, params.columnCode]
  );

  return (
    <ArticlesView
      filters={params}
      columns={columns}
      activeColumnName={activeColumnName}
      articlesData={data}
      loading={isFetching}
      error={isError ? errorMessage(error, '获取文章列表失败，请稍后重试') : null}
      onRetry={refetch}
      onParamChange={setParam}
      onResetFilters={resetFilters}
    />
  );
};
