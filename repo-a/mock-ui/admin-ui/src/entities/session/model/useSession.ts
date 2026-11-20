import { useCallback, useMemo } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useGetMeQuery } from '../api/sessionApi';
import { currentSiteSelected, selectCurrentSite } from './currentSiteSlice';
import { hasPermission, isSuperAdmin, siteMembership } from './permissions';

export function useCurrentSite() {
  const dispatch = useDispatch();
  const currentSite = useSelector(selectCurrentSite);
  const setCurrentSite = useCallback((site: string) => dispatch(currentSiteSelected(site)), [dispatch]);
  return { currentSite, setCurrentSite };
}

// 401 等任何失败都视为未登录
export function useSession() {
  const { data, isLoading, isFetching } = useGetMeQuery();
  const { currentSite, setCurrentSite } = useCurrentSite();
  const identity = data ?? null;

  return useMemo(() => {
    const membership = siteMembership(identity, currentSite);
    return {
      identity,
      loading: isLoading || (isFetching && !identity),
      currentSite,
      setCurrentSite,
      isSuperAdmin: isSuperAdmin(identity),
      roleInCurrentSite: membership?.role ?? null,
      permissionsInCurrentSite: membership?.permissions ?? [],
      hasPermission: (permission: string) => hasPermission(identity, currentSite, permission),
    };
  }, [identity, isLoading, isFetching, currentSite, setCurrentSite]);
}
