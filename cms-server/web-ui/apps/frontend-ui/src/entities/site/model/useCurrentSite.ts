import { useSelector } from 'react-redux';
import { useGetNavigationQuery, useGetSiteConfigQuery } from '../api/siteApi';
import { selectSiteCode } from './currentSiteSlice';
import type { NavigationNode, PublicSiteConfig } from './types';

const EMPTY_CONFIG: PublicSiteConfig = {};
const EMPTY_NAVIGATION: NavigationNode[] = [];

export function useSiteCode(): string {
  return useSelector(selectSiteCode);
}

// 站点切换时只读取 currentData，防止旧站点缓存在新站点首屏短暂串线
export function useCurrentSite() {
  const siteCode = useSiteCode();
  const { currentData: config = EMPTY_CONFIG } = useGetSiteConfigQuery(siteCode);
  const { currentData: navigation = EMPTY_NAVIGATION } = useGetNavigationQuery(siteCode);
  return { siteCode, config, navigation };
}
