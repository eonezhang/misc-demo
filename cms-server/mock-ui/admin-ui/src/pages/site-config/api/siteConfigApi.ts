import { baseApi } from '../../../shared/api';
import type { SiteConfigChange, SiteConfigItem, SiteConfigMap } from '../model/types';

const sitePath = (siteCode: string) => `/sites/${encodeURIComponent(siteCode)}`;

export const siteConfigApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getSiteConfig: builder.query<SiteConfigMap, string>({
      query: siteCode => `${sitePath(siteCode)}/config`,
      providesTags: ['SiteConfig'],
    }),
    updateSiteConfig: builder.mutation<SiteConfigItem, { siteCode: string; key: string; value: unknown }>({
      query: ({ siteCode, key, value }) => ({
        url: `${sitePath(siteCode)}/config/${encodeURIComponent(key)}`,
        method: 'PUT',
        body: { value },
      }),
      invalidatesTags: ['SiteConfig'],
    }),
    getSiteConfigChanges: builder.query<SiteConfigChange[], string>({
      query: siteCode => `${sitePath(siteCode)}/config-changes`,
      providesTags: ['SiteConfig'],
    }),
  }),
});

export const { useGetSiteConfigQuery, useUpdateSiteConfigMutation, useGetSiteConfigChangesQuery } = siteConfigApi;
