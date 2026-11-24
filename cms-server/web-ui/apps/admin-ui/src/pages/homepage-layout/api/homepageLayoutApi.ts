import { baseApi } from '../../../shared/api';
import type { HomepageLayoutData, UpdateHomepageLayoutArgs } from '../model/types';

const homepagePath = (siteCode: string) => `/sites/${encodeURIComponent(siteCode)}/homepage`;

export const homepageLayoutApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getHomepageLayout: builder.query<HomepageLayoutData, string>({
      query: homepagePath,
      providesTags: ['Homepage'],
    }),
    updateHomepageLayout: builder.mutation<HomepageLayoutData, UpdateHomepageLayoutArgs>({
      query: ({ siteCode, expectedVersion, modules }) => ({
        url: homepagePath(siteCode),
        method: 'PUT',
        body: { expectedVersion, modules },
      }),
      invalidatesTags: ['Homepage'],
    }),
  }),
});

export const { useGetHomepageLayoutQuery, useUpdateHomepageLayoutMutation } = homepageLayoutApi;
