export type { TagItem, TagVocabulary } from './model/types';
export {
  tagApi,
  useCreateTagMutation,
  useDeactivateTagMutation,
  useDeleteTagMutation,
  useGetTagVocabularyQuery,
  useGetTagsQuery,
  useMergeTagMutation,
  useRenameTagMutation,
} from './api/tagApi';
