import React from 'react';
import { buildHomepagePresentation } from '../../../entities/content';
import { findColumnName, useCurrentSite } from '../../../entities/site';
import { errorMessage } from '../../../shared/api';
import { useGetHomepageQuery } from '../api/homepageApi';
import { HomeView } from './HomeView';

export const HomePage: React.FC = () => {
  const { siteCode, config, navigation } = useCurrentSite();
  const { currentData, isFetching, isError, error, refetch } = useGetHomepageQuery(siteCode);
  const presentation = buildHomepagePresentation(
    currentData,
    navigation,
    columnCode => findColumnName(navigation, columnCode)
  );

  return (
    <HomeView
      siteName={config.siteName || siteCode}
      isLoading={isFetching && !currentData}
      errorMessage={isError ? errorMessage(error, '加载首页数据失败，请稍后重试') : null}
      onRetry={refetch}
      {...presentation}
    />
  );
};
