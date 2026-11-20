import { baseApi } from '../../../shared/api';
import type { CreateSiteInput, PlatformSite } from '../model/types';

export const platformSiteApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getSites: builder.query<PlatformSite[], void>({
      query: () => '/sites',
      providesTags: ['PlatformSite'],
    }),
    // 超管的 /me 站点列表随站点创建与启停变化
    createSite: builder.mutation<PlatformSite, CreateSiteInput>({
      query: body => ({ url: '/sites', method: 'POST', body }),
      invalidatesTags: ['PlatformSite', 'Identity'],
    }),
    toggleSite: builder.mutation<PlatformSite, { siteCode: string; enabled: boolean }>({
      query: ({ siteCode, enabled }) => ({
        url: `/sites/${encodeURIComponent(siteCode)}`,
        method: 'PATCH',
        body: { enabled },
      }),
      invalidatesTags: ['PlatformSite', 'Identity'],
    }),
  }),
});

export const { useGetSitesQuery, useCreateSiteMutation, useToggleSiteMutation } = platformSiteApi;
