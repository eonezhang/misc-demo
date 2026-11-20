import React from 'react';
import { useCurrentSite } from '../../../entities/site';
import { errorMessage } from '../../../shared/api';
import { useGetHomepageQuery } from '../api/homepageApi';
import { HomeView } from './HomeView';

export const HomePage: React.FC = () => {
  const { siteCode, config } = useCurrentSite();
  const { currentData, isFetching, isError, error, refetch } = useGetHomepageQuery(siteCode);

  return (
    <HomeView
      homepage={currentData}
      siteName={config.siteName || siteCode}
      isLoading={isFetching && !currentData}
      errorMessage={isError ? errorMessage(error, '加载首页数据失败，请稍后重试') : null}
      onRetry={refetch}
    />
  );
};
