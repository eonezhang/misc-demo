import { useCallback, useState } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useGetArticleQuery, type AdminArticle } from '../../../entities/article';

interface SavedArticle {
  siteCode: string;
  article: AdminArticle;
}

// 合并查询结果与最近一次写操作的响应：写操作完成到重新拉取之间仍展示最新版本
export function useEditorArticle(siteCode: string, articleId: number | undefined) {
  const { currentData: fetched, error } = useGetArticleQuery(
    articleId === undefined ? skipToken : { siteCode, articleId }
  );
  const [saved, setSaved] = useState<SavedArticle | null>(null);

  const savedIsNewer = saved != null
    && saved.siteCode === siteCode
    && saved.article.id === articleId
    && (!fetched || saved.article.version > fetched.version);
  const article = savedIsNewer ? saved.article : fetched ?? null;

  const remember = useCallback((art: AdminArticle) => setSaved({ siteCode, article: art }), [siteCode]);

  return { article, fetched, error, remember };
}
