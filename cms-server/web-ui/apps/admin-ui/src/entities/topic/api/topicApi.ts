import type { PublicTopicBlock } from '@cms/components';
import { baseApi, normalizeHtmlMediaUrls, normalizeMediaUrl, type PageResponse } from '../../../shared/api';
import type { AdminTopic, TopicArticleCandidate, TopicArticleCandidateParams, TopicDiff, TopicListParams, TopicPayload, TopicPreview, TopicRef, TopicReviewRecord } from '../model/types';

const path = ({ siteCode, topicId }: TopicRef) => `/sites/${encodeURIComponent(siteCode)}/topics/${topicId}`;

function normalizePreview(preview: TopicPreview): TopicPreview {
  const block = (value: PublicTopicBlock): PublicTopicBlock => ({
    ...value,
    imageUrl: normalizeMediaUrl(value.imageUrl),
    bodyHtml: normalizeHtmlMediaUrls(value.bodyHtml),
    items: value.items?.map(item => ({ ...item, url: normalizeMediaUrl(item.url) })),
    articles: value.articles?.map(article => ({ ...article, coverMediaUrl: normalizeMediaUrl(article.coverMediaUrl) })),
    cards: value.cards?.map(card => ({ ...card, imageUrl: normalizeMediaUrl(card.imageUrl) })),
  });
  return { ...preview, coverMediaUrl: normalizeMediaUrl(preview.coverMediaUrl),
    seo: { ...preview.seo, shareImageUrl: normalizeMediaUrl(preview.seo.shareImageUrl) },
    sections: preview.sections.map(section => ({ ...section,
      primary: section.primary ? block(section.primary) : null,
      secondary: section.secondary ? block(section.secondary) : null,
    })),
  };
}

export const topicApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getTopics: builder.query<PageResponse<AdminTopic>, TopicListParams>({
      query: ({ siteCode, ...params }) => ({ url: `/sites/${encodeURIComponent(siteCode)}/topics`, params }),
      providesTags: ['Topic'],
    }),
    getTopic: builder.query<AdminTopic, TopicRef>({ query: path, providesTags: (_r, _e, ref) => [{ type: 'Topic', id: ref.topicId }] }),
    getTopicArticleCandidates: builder.query<PageResponse<TopicArticleCandidate>, TopicArticleCandidateParams>({
      query: ({ siteCode, ...params }) => ({ url: `/sites/${encodeURIComponent(siteCode)}/topics/article-candidates`, params }),
    }),
    getTopicReviewQueue: builder.query<PageResponse<AdminTopic>, TopicListParams>({
      query: ({ siteCode, ...params }) => ({ url: `/sites/${encodeURIComponent(siteCode)}/topic-reviews`, params }),
      providesTags: ['TopicReview'],
    }),
    getTopicPreview: builder.query<TopicPreview, TopicRef>({
      query: ref => ({ url: `${path(ref)}/preview`, params: { source: 'ACTIVE_REVISION' } }),
      transformResponse: normalizePreview,
    }),
    previewTopic: builder.mutation<TopicPreview, TopicRef & { payload: TopicPayload }>({
      query: ({ payload, ...ref }) => ({ url: `${path(ref)}/preview`, method: 'POST', body: payload }),
      transformResponse: normalizePreview,
    }),
    getTopicDiff: builder.query<TopicDiff, TopicRef>({ query: ref => `${path(ref)}/diff` }),
    getTopicRecords: builder.query<TopicReviewRecord[], TopicRef>({ query: ref => `${path(ref)}/records` }),
    createTopic: builder.mutation<AdminTopic, { siteCode: string; payload: TopicPayload }>({
      query: ({ siteCode, payload }) => ({ url: `/sites/${encodeURIComponent(siteCode)}/topics`, method: 'POST', body: payload }),
      invalidatesTags: ['Topic'],
    }),
    updateTopic: builder.mutation<AdminTopic, TopicRef & { payload: TopicPayload }>({
      query: ({ payload, ...ref }) => ({ url: path(ref), method: 'PUT', body: payload }),
      invalidatesTags: (_r, _e, ref) => [{ type: 'Topic', id: ref.topicId }, 'Topic'],
    }),
    duplicateTopic: builder.mutation<AdminTopic, TopicRef>({ query: ref => ({ url: `${path(ref)}/duplicate`, method: 'POST' }), invalidatesTags: ['Topic'] }),
    deleteTopic: builder.mutation<void, TopicRef & { expectedVersion: number }>({
      query: ({ expectedVersion, ...ref }) => ({ url: path(ref), method: 'DELETE', params: { expectedVersion } }),
      invalidatesTags: ['Topic'],
    }),
    submitTopic: builder.mutation<AdminTopic, TopicRef & { payload: { expectedVersion: number; note?: string } }>({
      query: ({ payload, ...ref }) => ({ url: `${path(ref)}/submission`, method: 'POST', body: payload }),
      invalidatesTags: ['Topic', 'TopicReview'],
    }),
    withdrawTopicSubmission: builder.mutation<AdminTopic, TopicRef & { expectedVersion: number }>({
      query: ({ expectedVersion, ...ref }) => ({ url: `${path(ref)}/submission`, method: 'DELETE', params: { expectedVersion } }),
      invalidatesTags: ['Topic', 'TopicReview'],
    }),
    reviewTopic: builder.mutation<AdminTopic, TopicRef & { payload: { expectedVersion: number; decision: 'APPROVE' | 'REJECT'; reason?: string; publishAt?: string } }>({
      query: ({ payload, ...ref }) => ({ url: `${path(ref)}/review`, method: 'POST', body: payload }),
      invalidatesTags: ['Topic', 'TopicReview'],
    }),
    withdrawTopic: builder.mutation<AdminTopic, TopicRef & { payload: { expectedVersion: number; reason: string } }>({
      query: ({ payload, ...ref }) => ({ url: `${path(ref)}/withdrawal`, method: 'POST', body: payload }),
      invalidatesTags: ['Topic', 'TopicReview'],
    }),
    cancelTopicSchedule: builder.mutation<AdminTopic, TopicRef & { expectedVersion: number }>({
      query: ({ expectedVersion, ...ref }) => ({ url: `${path(ref)}/schedule`, method: 'DELETE', params: { expectedVersion } }),
      invalidatesTags: ['Topic', 'TopicReview'],
    }),
  }),
});

export const {
  useGetTopicsQuery, useGetTopicQuery, useGetTopicArticleCandidatesQuery, useGetTopicReviewQueueQuery, useGetTopicPreviewQuery,
  usePreviewTopicMutation, useGetTopicDiffQuery, useGetTopicRecordsQuery, useCreateTopicMutation,
  useUpdateTopicMutation, useDuplicateTopicMutation, useDeleteTopicMutation, useSubmitTopicMutation,
  useWithdrawTopicSubmissionMutation, useReviewTopicMutation, useWithdrawTopicMutation, useCancelTopicScheduleMutation,
} = topicApi;
