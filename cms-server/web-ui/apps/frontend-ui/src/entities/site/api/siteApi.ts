import { baseApi } from '../../../shared/api';
import type { NavigationNode, PublicSiteConfig } from '../model/types';

export const siteApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getSiteConfig: builder.query<PublicSiteConfig, string>({
      query: siteCode => `/sites/${encodeURIComponent(siteCode)}/config`,
    }),
    getNavigation: builder.query<NavigationNode[], string>({
      query: siteCode => `/sites/${encodeURIComponent(siteCode)}/navigation`,
    }),
  }),
});

export const { useGetSiteConfigQuery, useGetNavigationQuery } = siteApi;
