import { baseApi } from '../../../shared/api';
import type { TagItem, TagVocabulary } from '../model/types';

interface TagResponse {
  id: number;
  name: string;
  enabled: boolean;
  version: number;
  referenceCount: number;
}

interface TagVocabularyResponse {
  items: TagResponse[];
  maxTagsPerArticle: number;
}

interface TagRef {
  siteCode: string;
  tagId: number;
}

const tagsPath = (siteCode: string) => `/sites/${encodeURIComponent(siteCode)}/tags`;

function mapTagItems(items: TagResponse[]): TagItem[] {
  return items.map(tag => ({
    id: tag.id,
    name: tag.name,
    // Mirrors Tag.normalized() on the backend; the API does not return it.
    normalizedName: tag.name.trim().toLowerCase(),
    active: tag.enabled,
    referencedCount: tag.referenceCount,
    version: tag.version,
  }));
}

// 标签的改名、合并、停用都会改变文章上的标签，因此同时失效 Article
export const tagApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getTags: builder.query<TagItem[], string>({
      query: tagsPath,
      transformResponse: (data: TagVocabularyResponse) => mapTagItems(data.items),
      providesTags: ['Tag'],
    }),
    getTagVocabulary: builder.query<TagVocabulary, string>({
      query: tagsPath,
      transformResponse: (data: TagVocabularyResponse): TagVocabulary => ({
        items: mapTagItems(data.items),
        maxTagsPerArticle: data.maxTagsPerArticle,
      }),
      providesTags: ['Tag'],
    }),
    createTag: builder.mutation<TagItem, { siteCode: string; name: string }>({
      query: ({ siteCode, name }) => ({ url: tagsPath(siteCode), method: 'POST', body: { name } }),
      invalidatesTags: ['Tag'],
    }),
    renameTag: builder.mutation<TagItem, TagRef & { name: string; expectedVersion: number }>({
      query: ({ siteCode, tagId, name, expectedVersion }) => ({
        url: `${tagsPath(siteCode)}/${tagId}`,
        method: 'PUT',
        body: { name, expectedVersion },
      }),
      invalidatesTags: ['Tag', 'Article'],
    }),
    mergeTag: builder.mutation<void, TagRef & { targetTagId: number; expectedVersion: number }>({
      query: ({ siteCode, tagId, targetTagId, expectedVersion }) => ({
        url: `${tagsPath(siteCode)}/${tagId}/merge`,
        method: 'POST',
        body: { targetTagId, expectedVersion },
      }),
      invalidatesTags: ['Tag', 'Article'],
    }),
    deactivateTag: builder.mutation<void, TagRef & { expectedVersion: number }>({
      query: ({ siteCode, tagId, expectedVersion }) => ({
        url: `${tagsPath(siteCode)}/${tagId}/deactivate`,
        method: 'POST',
        body: { expectedVersion },
      }),
      invalidatesTags: ['Tag', 'Article'],
    }),
    deleteTag: builder.mutation<void, TagRef>({
      query: ({ siteCode, tagId }) => ({ url: `${tagsPath(siteCode)}/${tagId}`, method: 'DELETE' }),
      invalidatesTags: ['Tag'],
    }),
  }),
});

export const {
  useGetTagsQuery,
  useGetTagVocabularyQuery,
  useCreateTagMutation,
  useRenameTagMutation,
  useMergeTagMutation,
  useDeactivateTagMutation,
  useDeleteTagMutation,
} = tagApi;
