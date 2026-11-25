import { useCallback, useState } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useGetArticleQuery, type AccessPolicy, type AdminArticle } from '../../../entities/article';
import type { MediaItem } from '../../../entities/media';
import type { StaffIdentity } from '../../../entities/session';
import {
  appendDraftTag,
  clearDraftCover,
  createInitialDraftState,
  DEFAULT_MAX_TAGS_PER_ARTICLE,
  deriveEditorPermissions,
  editorArticleKey,
  generateDraftSlug,
  hydrateDraftState,
  insertDraftMedia,
  removeDraftTag,
  replaceDraftState,
  resolveEditorArticle,
  setDraftCover,
  toArticleDraftPayload,
  type AddTagResult,
  type ArticleDraftState,
  type RememberedEditorArticle,
} from './articleDraftWorkspace';

export function useArticleDraftWorkspace(
  siteCode: string,
  articleId: number | undefined,
  isNew: boolean,
  identity: StaffIdentity | null,
  maxTags: number = DEFAULT_MAX_TAGS_PER_ARTICLE
) {
  const { currentData: fetched, error: articleError } = useGetArticleQuery(
    articleId === undefined ? skipToken : { siteCode, articleId }
  );
  const [remembered, setRemembered] = useState<RememberedEditorArticle | null>(null);
  const [draft, setDraft] = useState<ArticleDraftState>(createInitialDraftState);

  const article = resolveEditorArticle(siteCode, articleId, fetched, remembered);

  if (fetched && articleId !== undefined && fetched.id === articleId) {
    const key = editorArticleKey(siteCode, articleId);
    if (draft.hydratedKey !== key) {
      setDraft(prev => hydrateDraftState(prev, key, fetched));
    }
  }

  const remember = useCallback(
    (saved: AdminArticle) => setRemembered({ siteCode, article: saved }),
    [siteCode]
  );

  const setField = <K extends keyof ArticleDraftState>(field: K, value: ArticleDraftState[K]) => {
    setDraft(prev => ({ ...prev, [field]: value }));
  };

  const form = {
    title: draft.title,
    setTitle: (title: string) => setField('title', title),
    slug: draft.slug,
    setSlug: (slug: string) => setField('slug', slug),
    summary: draft.summary,
    setSummary: (summary: string) => setField('summary', summary),
    bodyMarkdown: draft.bodyMarkdown,
    setBodyMarkdown: (bodyMarkdown: string) => setField('bodyMarkdown', bodyMarkdown),
    columnId: draft.columnId,
    setColumnId: (columnId: number | undefined) => setField('columnId', columnId),
    tags: draft.tags,
    maxTags,
    newTagInput: draft.newTagInput,
    setNewTagInput: (newTagInput: string) => setField('newTagInput', newTagInput),
    coverMediaId: draft.coverMediaId,
    coverMediaUrl: draft.coverMediaUrl,
    accessPolicy: draft.accessPolicy,
    setAccessPolicy: (accessPolicy: AccessPolicy) => setField('accessPolicy', accessPolicy),
    expectedVersion: draft.expectedVersion,
    setExpectedVersion: (expectedVersion: number) => setField('expectedVersion', expectedVersion),
    seoTitle: draft.seoTitle,
    setSeoTitle: (seoTitle: string) => setField('seoTitle', seoTitle),
    seoDesc: draft.seoDesc,
    setSeoDesc: (seoDesc: string) => setField('seoDesc', seoDesc),
    seoKeywords: draft.seoKeywords,
    setSeoKeywords: (seoKeywords: string) => setField('seoKeywords', seoKeywords),
    hydratedKey: draft.hydratedKey,
    replaceWith: (key: string, saved: AdminArticle) => setDraft(replaceDraftState(key, saved)),
    autoSlug: () => setDraft(generateDraftSlug),
    addTag: (tagName: string): AddTagResult => {
      const outcome = appendDraftTag(draft, tagName, maxTags);
      if (outcome.state !== draft) {
        setDraft(outcome.state);
      }
      return outcome.result;
    },
    removeTag: (tagName: string) => setDraft(prev => removeDraftTag(prev, tagName)),
    setCover: (item: MediaItem) => setDraft(prev => setDraftCover(prev, item)),
    clearCover: () => setDraft(clearDraftCover),
    insertMedia: (item: MediaItem) => setDraft(prev => insertDraftMedia(prev, item)),
    toPayload: () => toArticleDraftPayload(draft),
  };

  const permissions = deriveEditorPermissions(article, isNew, identity);

  return {
    article,
    articleError,
    form,
    permissions,
    remember,
  };
}

export type ArticleForm = ReturnType<typeof useArticleDraftWorkspace>['form'];
