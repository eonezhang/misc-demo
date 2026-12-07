import { useCallback, useEffect, useRef, useState } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { errorMessage, isApiError } from '../../../shared/api';
import { useCreateTopicMutation, useGetTopicQuery, useUpdateTopicMutation, type AdminTopic, type TopicDocument } from '../../../entities/topic';
import { documentFingerprint, emptyTopicDocument, topicDocumentOf } from './topicDocument';

export type SaveState = 'clean' | 'dirty' | 'saving' | 'conflict' | 'error';
interface WorkspaceOptions { siteCode: string; topicId?: number; canUpdate: boolean; canCreate: boolean; actorId?: number }
interface WorkspaceSnapshot {
  identity: string;
  document: TopicDocument;
  version: number;
  saveState: SaveState;
  topic: AdminTopic | null;
}

export function useTopicWorkspace({ siteCode, topicId, canUpdate, canCreate, actorId }: WorkspaceOptions) {
  const identity = `${siteCode}:${topicId ?? 'new'}`;
  const query = useGetTopicQuery(topicId === undefined ? skipToken : { siteCode, topicId });
  const [createTopic] = useCreateTopicMutation();
  const [updateTopic] = useUpdateTopicMutation();
  const [topic, setTopic] = useState<AdminTopic | null>(null);
  const [document, setDocument] = useState<TopicDocument>(emptyTopicDocument);
  const [version, setVersion] = useState(0);
  const [saveState, setSaveState] = useState<SaveState>('clean');
  const [message, setMessage] = useState<string | null>(null);
  const stateRef = useRef<WorkspaceSnapshot>({ identity, document, version, saveState, topic });
  useEffect(() => {
    stateRef.current = { identity, document, version, saveState, topic };
  }, [identity, document, version, saveState, topic]);
  const inFlight = useRef(false);
  const inFlightRequest = useRef<Promise<void> | null>(null);
  const saveRef = useRef<() => Promise<AdminTopic | null>>(async () => null);
  const [saveCycle, setSaveCycle] = useState(0);
  const editable = topicId === undefined
    ? canCreate
    : canUpdate && topic !== null && topic.authorId === actorId && topic.reviewState !== 'IN_REVIEW' && topic.reviewState !== 'APPROVED';
  const contentEditable = editable && query.currentData?.reviewState !== 'IN_REVIEW' && query.currentData?.reviewState !== 'APPROVED';

  const [previousIdentity, setPreviousIdentity] = useState(identity);
  if (previousIdentity !== identity) {
    setPreviousIdentity(identity);
    setTopic(null);
    setDocument(emptyTopicDocument());
    setVersion(0);
    setSaveState('clean');
    setMessage(null);
  }

  useEffect(() => {
    const fetched = query.currentData;
    if (!fetched || topicId === undefined || stateRef.current.saveState === 'conflict') return;
    if (stateRef.current.topic?.id === fetched.id && stateRef.current.saveState !== 'clean') return;
    setTopic(fetched);
    setDocument(topicDocumentOf(fetched));
    setVersion(fetched.version);
    setSaveState('clean');
  }, [query.currentData, topicId, identity]);

  const changeDocument = useCallback((change: TopicDocument | ((previous: TopicDocument) => TopicDocument)) => {
    const current = stateRef.current;
    if (!contentEditable || current.saveState === 'conflict') return;
    const next = typeof change === 'function' ? change(current.document) : change;
    stateRef.current = { ...current, document: next, saveState: 'dirty' };
    setDocument(next);
    setSaveState('dirty');
    setMessage(null);
  }, [contentEditable]);

  const save = useCallback(async (): Promise<AdminTopic | null> => {
    const captured = stateRef.current;
    if (captured.identity !== identity || inFlight.current || captured.saveState === 'conflict' || !contentEditable) return null;
    stateRef.current = { ...captured, saveState: 'saving' };
    inFlight.current = true;
    let finishRequest: () => void = () => undefined;
    const request = new Promise<void>(resolve => { finishRequest = resolve; });
    inFlightRequest.current = request;
    setSaveState('saving');
    setMessage(null);
    const fingerprint = documentFingerprint(captured.document);
    try {
      const saved = topicId === undefined
        ? await createTopic({ siteCode, payload: captured.document }).unwrap()
        : await updateTopic({ siteCode, topicId, payload: { ...captured.document, expectedVersion: captured.version } }).unwrap();
      const current = stateRef.current;
      const changedWhileSaving = current.identity !== captured.identity || documentFingerprint(current.document) !== fingerprint;
      if (current.identity === captured.identity) {
        setTopic(saved);
        setVersion(saved.version);
        stateRef.current = { ...current, document: changedWhileSaving ? current.document : topicDocumentOf(saved), version: saved.version, saveState: changedWhileSaving ? 'dirty' : 'clean', topic: saved };
        if (changedWhileSaving) setSaveState('dirty');
        else {
          setDocument(topicDocumentOf(saved));
          setSaveState('clean');
        }
        setMessage(`已保存 v${saved.version}`);
      }
      return saved;
    } catch (error) {
      if (stateRef.current.identity === captured.identity) {
        const conflict = isApiError(error) && error.status === 409;
        const nextState = conflict ? 'conflict' : 'error';
        stateRef.current = { ...stateRef.current, saveState: nextState };
        setSaveState(nextState);
        setMessage(conflict ? '版本冲突：他人已更新此专题。当前输入已保留，请复制内容后刷新，系统不会自动覆盖。' : errorMessage(error, '保存失败，修改仍保留在本页'));
      }
      return null;
    } finally {
      finishRequest();
      if (inFlightRequest.current === request) inFlightRequest.current = null;
      inFlight.current = false;
      if (stateRef.current.identity === captured.identity) setSaveCycle(cycle => cycle + 1);
    }
  }, [contentEditable, createTopic, identity, siteCode, topicId, updateTopic]);
  useEffect(() => {
    saveRef.current = save;
  }, [save]);

  const saveAndWait = useCallback(async (saveDirty = false): Promise<WorkspaceSnapshot | null> => {
    while (stateRef.current.identity === identity) {
      const pendingRequest = inFlightRequest.current;
      if (pendingRequest) {
        await pendingRequest;
        continue;
      }
      const current = stateRef.current;
      if (current.saveState === 'conflict' || current.saveState === 'error') return null;
      if (saveDirty && current.saveState === 'dirty') {
        if (!contentEditable || !await saveRef.current()) return null;
        continue;
      }
      return current;
    }
    return null;
  }, [contentEditable, identity]);

  useEffect(() => {
    if (topicId === undefined || saveState !== 'dirty' || !contentEditable) return;
    const timer = window.setTimeout(() => { void save(); }, 2000);
    return () => window.clearTimeout(timer);
  }, [document, contentEditable, save, saveCycle, saveState, topicId]);

  const pending = saveState === 'dirty' || saveState === 'error' || saveState === 'saving';
  const hasPendingChanges = useCallback(() => {
    const current = stateRef.current;
    return current.identity === identity && (current.saveState === 'dirty' || current.saveState === 'error' || current.saveState === 'saving');
  }, [identity]);
  useEffect(() => {
    if (!pending) return;
    const warn = (event: BeforeUnloadEvent) => { event.preventDefault(); event.returnValue = ''; };
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [pending]);

  return { topic, document, version, saveState, message, editable: contentEditable, loading: topicId !== undefined && !topic && !query.error, error: query.error, changeDocument, save, saveAndWait, hasPendingChanges };
}
