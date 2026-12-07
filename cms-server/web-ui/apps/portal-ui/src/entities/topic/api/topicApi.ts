import type { PublicTopicBlock, PublicTopicView } from '@cms/components';
import { baseApi, normalizeHtmlMediaUrls, normalizeMediaUrl, type PageResponse } from '../../../shared/api';
import type { PublicTopicSummary } from '../model/types';

function normalizeBlock(block: PublicTopicBlock): PublicTopicBlock {
  return {
    ...block,
    imageUrl: normalizeMediaUrl(block.imageUrl),
    bodyHtml: normalizeHtmlMediaUrls(block.bodyHtml),
    items: block.items?.map(item => ({ ...item, url: normalizeMediaUrl(item.url) })),
    cards: block.cards?.map(card => ({ ...card, imageUrl: normalizeMediaUrl(card.imageUrl) })),
    articles: block.articles?.map(article => ({ ...article, coverMediaUrl: normalizeMediaUrl(article.coverMediaUrl) })),
  };
}

export function normalizeTopic(topic: PublicTopicView): PublicTopicView {
  return {
    ...topic,
    coverMediaUrl: normalizeMediaUrl(topic.coverMediaUrl),
    seo: { ...topic.seo, shareImageUrl: normalizeMediaUrl(topic.seo.shareImageUrl) },
    sections: topic.sections.map(section => ({
      ...section,
      primary: section.primary ? normalizeBlock(section.primary) : null,
      secondary: section.secondary ? normalizeBlock(section.secondary) : null,
    })),
  };
}

interface TopicRef { siteCode: string; slug: string }
interface TopicListQuery { siteCode: string; page?: number; size?: number }

export const topicApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getTopic: builder.query<PublicTopicView, TopicRef>({
      query: ({ siteCode, slug }) => `/sites/${encodeURIComponent(siteCode)}/topics/${encodeURIComponent(slug)}`,
      transformResponse: normalizeTopic,
      providesTags: (_result, _error, { siteCode, slug }) => [{ type: 'PublicTopic', id: `${siteCode}:${slug}` }],
    }),
    getTopics: builder.query<PageResponse<PublicTopicSummary>, TopicListQuery>({
      query: ({ siteCode, page = 0, size = 20 }) => ({
        url: `/sites/${encodeURIComponent(siteCode)}/topics`,
        params: { page, size },
      }),
      transformResponse: (page: PageResponse<PublicTopicSummary>) => ({
        ...page,
        items: page.items.map(topic => ({ ...topic, coverMediaUrl: normalizeMediaUrl(topic.coverMediaUrl) })),
      }),
      providesTags: (_result, _error, { siteCode }) => [{ type: 'PublicTopic', id: siteCode }],
      keepUnusedDataFor: 300,
    }),
  }),
});

export const { useGetTopicQuery, useGetTopicsQuery } = topicApi;
