import { baseApi } from '../../../shared/api';
import { normalizeArticleSummary } from '../../../entities/article';
import type { PublicHomepage } from '../model/types';

export const homepageApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getHomepage: builder.query<PublicHomepage, string>({
      query: siteCode => `/sites/${encodeURIComponent(siteCode)}/homepage`,
      transformResponse: (data: PublicHomepage) => ({
        ...data,
        modules: (data.modules || []).map(mod => {
          const articles = (mod.items || mod.articles || []).map(normalizeArticleSummary);
          return { ...mod, items: articles, articles };
        }),
      }),
    }),
  }),
});

export const { useGetHomepageQuery } = homepageApi;
