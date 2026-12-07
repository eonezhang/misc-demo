import { skipToken } from '@reduxjs/toolkit/query';
import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import type { MediaItem } from '../../../entities/media';
import { useSession } from '../../../entities/session';
import { useGetTopicArticleCandidatesQuery, useGetTopicRecordsQuery, usePreviewTopicMutation, useSubmitTopicMutation, useWithdrawTopicSubmissionMutation, type TopicPreview } from '../../../entities/topic';
import { errorMessage } from '../../../shared/api';
import { useToasts, ToastContainer } from '../../../shared/ui';
import { updateBlock } from '../model/topicDocument';
import { validateTopicSubmission, type TopicValidationError } from '../model/topicValidation';
import { useTopicWorkspace } from '../model/useTopicWorkspace';
import { TopicEditorView, type MediaTarget } from './TopicEditorView';

export function TopicEditorPage() {
  const { currentSite, identity, hasPermission } = useSession();
  const { id } = useParams();
  const topicId = id === undefined ? undefined : Number(id);
  const navigate = useNavigate();
  const { toasts, addToast, dismissToast } = useToasts();
  const workspace = useTopicWorkspace({ siteCode: currentSite, topicId, canCreate: hasPermission('topic:create'), canUpdate: hasPermission('topic:update'), actorId: identity?.staffAccountId });
  const changeWorkspaceDocument = workspace.changeDocument;
  const saveAndWait = workspace.saveAndWait;
  const hasPendingChanges = workspace.hasPendingChanges;
  const [previewTopic, { isLoading: previewing }] = usePreviewTopicMutation();
  const [submitTopic] = useSubmitTopicMutation();
  const [withdrawSubmission] = useWithdrawTopicSubmissionMutation();
  const [preview, setPreview] = useState<TopicPreview | null>(null);
  const [previewKind, setPreviewKind] = useState<'draft' | 'published' | null>(null);
  const records = useGetTopicRecordsQuery(workspace.topic?.reviewState === 'REJECTED'
    ? { siteCode: currentSite, topicId: workspace.topic.id } : skipToken);
  const rejectionReason = records.currentData?.find(record => record.conclusion === 'REJECT')?.reason;
  const [selectedBlockKey, setSelectedBlockKey] = useState<string | null>(null);
  const [validationError, setValidationError] = useState<TopicValidationError | null>(null);
  const [articleQuery, setArticleQuery] = useState('');
  const [articlePage, setArticlePage] = useState(0);
  const [knownArticles, setKnownArticles] = useState<Record<number, string>>({});
  const articlesQuery = useGetTopicArticleCandidatesQuery({ siteCode: currentSite, q: articleQuery.trim() || undefined, page: articlePage, size: 20 });

  const articles = articlesQuery.currentData?.items;
  const [collectedArticles, setCollectedArticles] = useState(articles);
  if (collectedArticles !== articles) {
    setCollectedArticles(articles);
    if (articles?.length) {
      setKnownArticles(previous => {
        const next = { ...previous };
        articles.forEach(article => { next[article.id] = article.title; });
        return next;
      });
    }
  }

  const [previousIdentity, setPreviousIdentity] = useState(`${currentSite}:${topicId ?? 'new'}`);
  const editorIdentity = `${currentSite}:${topicId ?? 'new'}`;
  if (previousIdentity !== editorIdentity) {
    setPreviousIdentity(editorIdentity);
    setPreview(null);
    setPreviewKind(null);
    setSelectedBlockKey(null);
    setValidationError(null);
    setArticleQuery('');
    setArticlePage(0);
    setKnownArticles({});
  }

  useEffect(() => {
    const guard = (event: MouseEvent) => {
      if (!hasPendingChanges()) return;
      if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
      const anchor = event.target instanceof Element ? event.target.closest('a[href]') : null;
      if (!(anchor instanceof HTMLAnchorElement) || anchor.target === '_blank') return;
      const target = new URL(anchor.href, window.location.href);
      if (target.origin !== window.location.origin || target.href === window.location.href) return;
      event.preventDefault();
      if (!window.confirm('当前专题尚未保存完成，将等待保存后离开。保存失败会留在本页。确定继续吗？')) return;
      void saveAndWait(true).then(saved => {
        if (saved) navigate(`${target.pathname}${target.search}${target.hash}`);
        else addToast('error', '保存未完成，已留在当前专题；请处理保存错误后再离开');
      });
    };
    document.addEventListener('click', guard, true);
    return () => document.removeEventListener('click', guard, true);
  }, [navigate, saveAndWait, hasPendingChanges, addToast]);

  const changeDocument = useCallback((change: Parameters<typeof workspace.changeDocument>[0]) => {
    changeWorkspaceDocument(change);
    setPreview(null);
    setPreviewKind(null);
    setValidationError(null);
  }, [changeWorkspaceDocument]);

  const save = async () => {
    const saved = await workspace.save();
    if (saved && topicId === undefined) navigate(`/topics/${saved.id}/edit`, { replace: true });
  };
  const previewUnsaved = async () => {
    if (!workspace.topic) return;
    try {
      const settled = await workspace.saveAndWait();
      if (!settled) throw new Error('保存未完成，请处理保存错误后再预览');
      setPreview(await previewTopic({ siteCode: currentSite, topicId: workspace.topic.id, payload: { ...settled.document, expectedVersion: settled.version } }).unwrap());
      setPreviewKind('draft');
    } catch (error) { addToast('error', errorMessage(error, '预览失败')); }
  };
  const previewPublished = async () => {
    if (!workspace.topic?.publishedContent) return;
    try {
      const saved = await workspace.saveAndWait();
      if (!saved) throw new Error('保存未完成，请处理保存错误后再预览');
      setPreview(await previewTopic({ siteCode: currentSite, topicId: workspace.topic.id, payload: { ...workspace.topic.publishedContent, expectedVersion: saved.version } }).unwrap());
      setPreviewKind('published');
    } catch (error) { addToast('error', errorMessage(error, '当前公开版本预览失败')); }
  };
  const submit = async () => {
    if (!workspace.topic) return;
    const saved = await workspace.saveAndWait();
    if (!saved || saved.saveState !== 'clean') {
      addToast('warning', '请先等待保存完成，再提交审核');
      return;
    }
    const invalid = validateTopicSubmission(saved.document);
    if (invalid) {
      setValidationError(invalid);
      setSelectedBlockKey(invalid.blockKey ?? null);
      window.setTimeout(() => {
        const target = document.getElementById(invalid.fieldId);
        target?.focus();
        if (typeof target?.scrollIntoView === 'function') target.scrollIntoView({ block: 'center' });
      });
      return;
    }
    const note = window.prompt('提交说明（将保留在审核记录中）：', '专题内容已完成，请审核');
    if (note === null) return;
    try {
      await submitTopic({ siteCode: currentSite, topicId: saved.topic?.id ?? workspace.topic.id, payload: { expectedVersion: saved.version, note: note.trim() || undefined } }).unwrap();
      addToast('success', '专题已提交独立审核');
    } catch (error) { addToast('error', errorMessage(error, '提审失败，请检查草稿警告和版本')); }
  };
  const withdraw = async () => {
    if (!workspace.topic) return;
    const saved = await workspace.saveAndWait();
    if (!saved) {
      addToast('error', '保存未完成，请处理保存错误后再撤回提审');
      return;
    }
    try {
      await withdrawSubmission({ siteCode: currentSite, topicId: workspace.topic.id, expectedVersion: saved.version }).unwrap();
      addToast('success', '已撤回提审，可以继续编辑');
    } catch (error) { addToast('error', errorMessage(error, '撤回提审失败')); }
  };
  const selectMedia = (media: MediaItem, target: MediaTarget) => {
    if (target.field === 'cover') changeDocument(previous => ({ ...previous, coverMediaId: media.id }));
    else if (target.field === 'share') changeDocument(previous => ({ ...previous, seo: { ...previous.seo, shareImageMediaId: media.id } }));
    else if (target.blockKey) changeDocument(previous => {
      const block = previous.sections.flatMap(section => [section.primary, section.secondary]).find(item => item?.key === target.blockKey);
      if (!block) return previous;
      if (target.field === 'image') return updateBlock(previous, block.key, { imageMediaId: media.id, imageAlt: media.originalFilename });
      if (target.field === 'card') return updateBlock(previous, block.key, { cards: block.cards?.map((card, index) => index === target.itemIndex ? { ...card, mediaId: media.id, alt: card.alt || media.originalFilename } : card) });
      const item = { mediaId: media.id, alt: media.originalFilename, caption: '', link: null };
      return updateBlock(previous, block.key, { items: target.itemIndex === undefined ? [...(block.items ?? []), item] : block.items?.map((value, index) => index === target.itemIndex ? { ...value, ...item } : value) });
    });
  };
  if (workspace.loading) return <p role="status">正在加载专题</p>;
  if (workspace.error) return <div role="alert"><h1>无法读取专题</h1><p>{errorMessage(workspace.error, '请稍后重试')}</p></div>;
  return <><ToastContainer toasts={toasts} onDismiss={dismissToast} /><TopicEditorView siteCode={currentSite} topic={workspace.topic} document={workspace.document} version={workspace.version} saveState={workspace.saveState} message={previewing ? '正在生成预览…' : workspace.message} editable={workspace.editable} canSubmit={Boolean(workspace.topic && hasPermission('topic:submit') && workspace.topic.authorId === identity?.staffAccountId && ['DRAFT', 'REJECTED'].includes(workspace.topic.reviewState))} preview={preview} validationError={validationError} selectedBlockKey={selectedBlockKey} onSelectBlock={setSelectedBlockKey} onChange={changeDocument} onSave={() => { void save(); }} onSubmit={() => { void submit(); }} onPreview={() => { void previewUnsaved(); }} onPreviewPublished={topicHasPublishedContent(workspace.topic) ? () => { void previewPublished(); } : undefined} previewKind={previewKind} rejectionReason={rejectionReason ?? null} onMedia={selectMedia} availableArticles={articlesQuery.currentData?.items ?? []} articleTitles={knownArticles} articleQuery={articleQuery} onArticleQueryChange={query => { setArticleQuery(query); setArticlePage(0); }} articlePage={articlePage} articleTotalPages={articlesQuery.currentData?.totalPages ?? 0} articlesLoading={articlesQuery.isFetching} onArticlePageChange={setArticlePage} canWithdrawSubmission={Boolean(workspace.topic?.reviewState === 'IN_REVIEW' && workspace.topic.authorId === identity?.staffAccountId && hasPermission('topic:withdrawSubmission'))} onWithdrawSubmission={() => { void withdraw(); }} /></>;
}

function topicHasPublishedContent(topic: ReturnType<typeof useTopicWorkspace>['topic']) {
  return topic?.publicationState === 'PUBLISHED' && topic.publishedContent != null;
}
