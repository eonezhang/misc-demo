import React from 'react';
import { useParams } from 'react-router-dom';
import { skipToken } from '@reduxjs/toolkit/query';
import { useGetArticleDetailQuery } from '../../../entities/article';
import { useCurrentSite } from '../../../entities/site';
import { errorMessage } from '../../../shared/api';
import { useDocumentTitle } from '../../../shared/lib';
import { ArticleDetailView } from './ArticleDetailView';

export const ArticleDetailPage: React.FC = () => {
  const { siteCode, config } = useCurrentSite();
  const { slug } = useParams<{ slug: string }>();
  const { currentData: article, isFetching, isError, error } = useGetArticleDetailQuery(
    slug ? { siteCode, slug } : skipToken
  );

  useDocumentTitle(
    article ? article.effectiveSeo?.title || `${article.title} — ${config.siteName || siteCode}` : null
  );

  return (
    <ArticleDetailView
      article={article}
      loading={isFetching && !article}
      error={
        !slug ? '未指定文章标识' : isError ? errorMessage(error, '文章不存在或已被撤回') : null
      }
    />
  );
};
