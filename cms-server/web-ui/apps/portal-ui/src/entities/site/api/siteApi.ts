import { baseApi } from '../../../shared/api';
import type { NavigationNode, PublicSiteConfig } from '../model/types';

interface RawPublicSiteConfigResponse {
  siteCode: string;
  values: Omit<PublicSiteConfig, 'siteCode' | 'configured'>;
  configured: Record<string, boolean>;
}

export const siteApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getSiteConfig: builder.query<PublicSiteConfig, string>({
      query: siteCode => `/sites/${encodeURIComponent(siteCode)}/config`,
      transformResponse: (data: RawPublicSiteConfigResponse): PublicSiteConfig => ({
        ...data.values,
        siteCode: data.siteCode,
        configured: data.configured,
      }),
    }),
    getNavigation: builder.query<NavigationNode[], string>({
      query: siteCode => `/sites/${encodeURIComponent(siteCode)}/navigation`,
    }),
  }),
});

export const { useGetSiteConfigQuery, useGetNavigationQuery } = siteApi;
