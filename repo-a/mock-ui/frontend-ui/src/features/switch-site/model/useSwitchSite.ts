import { useCallback, useEffect } from 'react';
import { useDispatch } from 'react-redux';
import { useSearchParams } from 'react-router-dom';
import { siteSelected, useSiteCode } from '../../../entities/site';

export function useSwitchSite() {
  const dispatch = useDispatch();
  const [, setSearchParams] = useSearchParams();

  return useCallback(
    (code: string) => {
      dispatch(siteSelected(code));
      setSearchParams(prev => {
        const next = new URLSearchParams(prev);
        next.set('site', code);
        return next;
      });
    },
    [dispatch, setSearchParams]
  );
}

// 浏览器前进/后退改变 ?site 时，把站点同步回 store
export function useSiteFromUrl() {
  const dispatch = useDispatch();
  const siteCode = useSiteCode();
  const [searchParams] = useSearchParams();
  const urlSite = searchParams.get('site');

  useEffect(() => {
    if (urlSite && urlSite !== siteCode) {
      dispatch(siteSelected(urlSite));
    }
  }, [dispatch, urlSite, siteCode]);
}
