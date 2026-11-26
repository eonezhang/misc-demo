import { baseApi } from '../../../shared/api';
import { normalizeArticleSummary } from '../../../entities/article';
import type { PublicHomepage } from '../model/types';

export const homepageApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getHomepage: builder.query<PublicHomepage, string>({
      query: siteCode => `/sites/${encodeURIComponent(siteCode)}/homepage`,
      transformResponse: (data: PublicHomepage) => ({
        ...data,
        modules: (data.modules || []).map(mod => ({
          ...mod,
          items: mod.items.map(normalizeArticleSummary),
        })),
      }),
    }),
  }),
});

export const { useGetHomepageQuery } = homepageApi;
