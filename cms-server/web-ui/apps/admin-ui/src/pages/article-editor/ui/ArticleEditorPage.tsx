import React, { useCallback, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { skipToken } from '@reduxjs/toolkit/query';
import {
  useCreateArticleMutation,
  useGetArticleDiffQuery,
  useSubmitArticleMutation,
  useUpdateArticleMutation,
} from '../../../entities/article';
import { useGetColumnsQuery, type ColumnItem } from '../../../entities/column';
import type { MediaItem } from '../../../entities/media';
import { useSession } from '../../../entities/session';
import { useGetTagVocabularyQuery, type TagItem } from '../../../entities/tag';
import { errorMessage } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import {
  DEFAULT_MAX_TAGS_PER_ARTICLE,
  editorArticleKey,
  formatDraftSaveError,
  formatDraftSubmitError,
} from '../model/articleDraftWorkspace';
import type { MediaPickerTarget } from '../model/types';
import { useArticleDraftWorkspace } from '../model/useArticleDraftWorkspace';
import { ArticleEditorView } from './ArticleEditorView';

const EMPTY_COLUMNS: ColumnItem[] = [];
const EMPTY_TAGS: TagItem[] = [];

export const ArticleEditorPage: React.FC = () => {
  const { currentSite, identity } = useSession();
  const { id } = useParams<{ id: string }>();
  const isNew = !id || id === 'new';
  const parsedId = isNew ? NaN : parseInt(id, 10);
  const articleId = Number.isNaN(parsedId) ? undefined : parsedId;
  const navigate = useNavigate();
  const { toasts, addToast, dismissToast } = useToasts();

  const { currentData: columns = EMPTY_COLUMNS, error: columnsError } = useGetColumnsQuery(currentSite);
  const { currentData: tagVocabulary, error: tagsError } = useGetTagVocabularyQuery(currentSite);
  const existingTags = tagVocabulary?.items ?? EMPTY_TAGS;
  const maxTagsPerArticle = tagVocabulary?.maxTagsPerArticle ?? DEFAULT_MAX_TAGS_PER_ARTICLE;

  const { article, articleError, form, permissions, remember } = useArticleDraftWorkspace(
    currentSite,
    articleId,
    isNew,
    identity,
    maxTagsPerArticle
  );
  useErrorToast(columnsError, '加载栏目失败', addToast);
  useErrorToast(tagsError, '加载标签失败', addToast);
  useErrorToast(articleError, '加载文章详情失败', addToast);

  const [diffOpen, setDiffOpen] = useState(false);
  const {
    currentData: articleDiff,
    isFetching: diffLoading,
    error: diffQueryError,
  } = useGetArticleDiffQuery(
    diffOpen && !isNew && article ? { siteCode: currentSite, articleId: article.id } : skipToken
  );

  const [createArticle, { isLoading: creating }] = useCreateArticleMutation();
  const [updateArticle, { isLoading: updating }] = useUpdateArticleMutation();
  const [submitArticle, { isLoading: submitting }] = useSubmitArticleMutation();
  const saving = creating || updating || submitting;

  const handleAddTag = (tagName: string) => {
    if (form.addTag(tagName) === 'limit') {
      addToast('warning', `文章标签已达到本站上限 (${maxTagsPerArticle}个)`);
    }
  };

  const handleSelectMedia = (item: MediaItem, target: MediaPickerTarget) => {
    if (target === 'cover') {
      form.setCover(item);
      addToast('success', `已将 ${item.originalFilename} 设为封面`);
    } else {
      form.insertMedia(item);
      addToast('success', `已在正文中插入媒体占位符 ID: #${item.id}`);
    }
  };

  const handleSaveDraft = async () => {
    if (!form.title.trim()) {
      addToast('warning', '文章标题必填');
      return;
    }
    const payload = form.toPayload();

    try {
      if (isNew) {
        const created = await createArticle({ siteCode: currentSite, payload }).unwrap();
        remember(created);
        form.replaceWith(editorArticleKey(currentSite, created.id), created);
        addToast('success', '草稿创建成功');
        navigate(`/articles/${created.id}/edit`);
      } else {
        const updated = await updateArticle({
          siteCode: currentSite,
          articleId: article!.id,
          payload: { expectedVersion: form.expectedVersion, ...payload },
        }).unwrap();
        remember(updated);
        form.replaceWith(editorArticleKey(currentSite, updated.id), updated);
        addToast('success', `保存成功 (版本推进至 v${updated.version})`);
      }
    } catch (err: unknown) {
      addToast('error', formatDraftSaveError(err));
    }
  };

  const handleSubmitReview = async () => {
    if (isNew || !article) return;
    const note = window.prompt('送审说明（将记录在审核队列与审核历史）：', '请审核本篇内容');
    if (note === null) return;

    try {
      const sub = await submitArticle({
        siteCode: currentSite,
        articleId: article.id,
        payload: { expectedVersion: form.expectedVersion, note: note.trim() || undefined },
      }).unwrap();
      remember(sub);
      form.replaceWith(editorArticleKey(currentSite, sub.id), sub);
      addToast('success', '文章已成功提交进入审校流程');
    } catch (err: unknown) {
      addToast('error', formatDraftSubmitError(err));
    }
  };

  const handleOpenDiff = useCallback(() => {
    if (isNew || !article) return;
    setDiffOpen(true);
  }, [isNew, article]);

  const handleCloseDiff = useCallback(() => setDiffOpen(false), []);

  // 与旧实现一致：非法 id 时一直停留在加载态；加载失败则展示表单
  const loading = !isNew && !article && !articleError;

  return (
    <ArticleEditorView
      siteCode={currentSite}
      isNew={isNew}
      loading={loading}
      saving={saving}
      article={article}
      columns={columns}
      existingTags={existingTags}
      form={form}
      permissions={permissions}
      diffOpen={diffOpen}
      articleDiff={diffQueryError ? null : articleDiff ?? null}
      diffLoading={diffLoading}
      diffError={diffQueryError ? errorMessage(diffQueryError, '当前没有可查看的版本差异') : null}
      toasts={toasts}
      onDismissToast={dismissToast}
      onAddTag={handleAddTag}
      onSelectMedia={handleSelectMedia}
      onSaveDraft={handleSaveDraft}
      onSubmitReview={handleSubmitReview}
      onOpenDiff={handleOpenDiff}
      onCloseDiff={handleCloseDiff}
    />
  );
};
