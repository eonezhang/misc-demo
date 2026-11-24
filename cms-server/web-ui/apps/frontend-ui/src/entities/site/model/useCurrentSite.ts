import { useSelector } from 'react-redux';
import { useGetNavigationQuery, useGetSiteConfigQuery } from '../api/siteApi';
import { selectSiteCode } from './currentSiteSlice';
import type { NavigationNode, PublicSiteConfig } from './types';

const EMPTY_CONFIG: PublicSiteConfig = {};
const EMPTY_NAVIGATION: NavigationNode[] = [];

export function useSiteCode(): string {
  return useSelector(selectSiteCode);
}

// 配置或导航请求失败时退回空值，页面仍可按站点码渲染
export function useCurrentSite() {
  const siteCode = useSiteCode();
  const { data: config = EMPTY_CONFIG } = useGetSiteConfigQuery(siteCode);
  const { data: navigation = EMPTY_NAVIGATION } = useGetNavigationQuery(siteCode);
  return { siteCode, config, navigation };
}
