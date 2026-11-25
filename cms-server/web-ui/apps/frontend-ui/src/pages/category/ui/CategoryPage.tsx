import React, { useMemo } from 'react';
import { Navigate, useSearchParams } from 'react-router-dom';
import { articleListPath } from '../../../entities/article';
import { flattenColumns, useGetNavigationQuery, useSiteCode } from '../../../entities/site';
import { errorMessage } from '../../../shared/api';
import { LoadingState, StatePanel } from '../../../shared/ui';

export const CategoryPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const siteCode = useSiteCode();
  const categoryName = searchParams.get('name')?.trim();
  const { currentData: navigation, isFetching, isError, error, refetch } = useGetNavigationQuery(siteCode);
  const columns = useMemo(() => flattenColumns(navigation ?? []), [navigation]);

  if (!categoryName || categoryName === '全部') {
    return <Navigate replace to={articleListPath({ siteCode })} />;
  }
  if (isFetching && !navigation) return <LoadingState message="正在解析栏目..." />;
  if (isError && !navigation) {
    return (
      <div className="shell py-[var(--spacing-48)]">
        <StatePanel
          tone="danger"
          title="栏目内容加载失败"
          description={errorMessage(error, '无法读取站点导航')}
          action={<button type="button" onClick={refetch}>重试</button>}
        />
      </div>
    );
  }

  const column = columns.find(item => item.name === categoryName || item.code === categoryName);
  if (!column) {
    return (
      <div className="shell py-[var(--spacing-48)]">
        <StatePanel title="栏目不存在" description={`本站没有名为“${categoryName}”的公开栏目`} />
      </div>
    );
  }

  return <Navigate replace to={articleListPath({ siteCode, columnCode: column.code })} />;
};
