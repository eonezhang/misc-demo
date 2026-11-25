import { useCallback, useMemo } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  parseArticleListParams,
  type ArticleListParamKey,
  type ArticleListParams,
} from './articleListParams';

export type { ArticleListParamKey, ArticleListParams } from './articleListParams';

// 列表筛选以 URL 为唯一来源，刷新与前进/后退都能还原
export function useArticleListParams() {
  const [searchParams, setSearchParams] = useSearchParams();

  const params = useMemo<ArticleListParams>(
    () => parseArticleListParams(searchParams),
    [searchParams]
  );

  const setParam = useCallback(
    (key: ArticleListParamKey, value: string | null) => {
      setSearchParams(prev => {
        const next = new URLSearchParams(prev);
        if (value) {
          next.set(key, value);
        } else {
          next.delete(key);
        }
        // 改变筛选维度时回到第 0 页
        if (key !== 'page') {
          next.set('page', '0');
        }
        return next;
      });
    },
    [setSearchParams]
  );

  const resetFilters = useCallback(() => {
    setSearchParams(prev => {
      const next = new URLSearchParams();
      const currentSite = prev.get('site');
      if (currentSite) next.set('site', currentSite);
      return next;
    });
  }, [setSearchParams]);

  return { params, setParam, resetFilters };
}
