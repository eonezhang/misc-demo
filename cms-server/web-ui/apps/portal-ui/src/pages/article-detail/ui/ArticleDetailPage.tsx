import React from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useParams } from 'react-router-dom';
import { useGetArticleDetailQuery, useGetArticlesQuery } from '../../../entities/article';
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
  const { currentData: relatedPage } = useGetArticlesQuery(
    article
      ? {
          siteCode,
          columnCode: article.columnCode,
          sort: '-publishedAt',
          page: 0,
          size: 4,
        }
      : skipToken
  );

  useDocumentTitle(
    article
      ? article.seo.effectiveTitle || `${article.title} — ${config.siteName || siteCode}`
      : null
  );

  return (
    <ArticleDetailView
      article={article}
      relatedArticles={(relatedPage?.items ?? []).filter(item => item.slug !== article?.slug).slice(0, 3)}
      loading={isFetching && !article}
      error={!slug ? '未指定文章标识' : isError ? errorMessage(error, '文章不存在或已被撤回') : null}
    />
  );
};
