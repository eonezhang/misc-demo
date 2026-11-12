import { baseApi, normalizeMediaUrl, type PageResponse } from '../../../shared/api';
import type { MediaItem, MediaQueryParams } from '../model/types';

function normalizeMediaItem(item: MediaItem): MediaItem {
  return { ...item, url: normalizeMediaUrl(item.url) || item.url, thumbnailUrl: normalizeMediaUrl(item.thumbnailUrl) };
}

export const mediaApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getMedia: builder.query<PageResponse<MediaItem>, MediaQueryParams>({
      query: ({ siteCode, page = 0, size = 24, ...filters }) => ({
        url: `/sites/${encodeURIComponent(siteCode)}/media`,
        params: { ...filters, uploaderId: filters.uploaderId || undefined, page, size },
      }),
      transformResponse: (data: PageResponse<MediaItem>) => ({ ...data, items: data.items.map(normalizeMediaItem) }),
      providesTags: ['Media'],
    }),
    uploadMedia: builder.mutation<MediaItem, { siteCode: string; file: File }>({
      query: ({ siteCode, file }) => {
        const body = new FormData();
        body.append('file', file);
        return { url: `/sites/${encodeURIComponent(siteCode)}/media`, method: 'POST', body };
      },
      transformResponse: normalizeMediaItem,
      invalidatesTags: ['Media'],
    }),
    deleteMedia: builder.mutation<void, { siteCode: string; mediaId: number }>({
      query: ({ siteCode, mediaId }) => ({
        url: `/sites/${encodeURIComponent(siteCode)}/media/${mediaId}`,
        method: 'DELETE',
      }),
      invalidatesTags: ['Media'],
    }),
  }),
});

export const { useGetMediaQuery, useUploadMediaMutation, useDeleteMediaMutation } = mediaApi;
