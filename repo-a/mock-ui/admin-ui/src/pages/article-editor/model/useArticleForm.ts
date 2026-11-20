import { useState } from 'react';
import type { AccessPolicy, AdminArticle, ArticleDraftPayload } from '../../../entities/article';
import type { MediaItem } from '../../../entities/media';

const MAX_TAGS = 10;

export type AddTagResult = 'added' | 'skipped' | 'limit';

export function useArticleForm() {
  const [title, setTitle] = useState('');
  const [slug, setSlug] = useState('');
  const [summary, setSummary] = useState('');
  const [bodyMarkdown, setBodyMarkdown] = useState('');
  const [columnId, setColumnId] = useState<number | undefined>(undefined);
  const [tags, setTags] = useState<string[]>([]);
  const [newTagInput, setNewTagInput] = useState('');
  const [coverMediaId, setCoverMediaId] = useState<number | undefined>(undefined);
  const [coverMediaUrl, setCoverMediaUrl] = useState<string | null>(null);
  const [accessPolicy, setAccessPolicy] = useState<AccessPolicy>('FREE');
  const [expectedVersion, setExpectedVersion] = useState<number>(0);
  const [seoTitle, setSeoTitle] = useState('');
  const [seoDesc, setSeoDesc] = useState('');
  const [seoKeywords, setSeoKeywords] = useState('');
  // 已回填到表单的文章键（site:id），同一篇文章只回填一次，避免重新拉取覆盖未保存的编辑
  const [hydratedKey, setHydratedKey] = useState<string | null>(null);

  const applyArticle = (art: AdminArticle) => {
    setTitle(art.title);
    setSlug(art.slug);
    setSummary(art.summary || '');
    setBodyMarkdown(art.bodyMarkdown || '');
    setColumnId(art.columnId || undefined);
    setTags((art.tags || []).map(t => t.name));
    setCoverMediaId(art.coverMediaId || undefined);
    setCoverMediaUrl(art.coverMediaUrl || null);
    setAccessPolicy(art.accessPolicy);
    setExpectedVersion(art.version);
    if (art.seo) {
      setSeoTitle(art.seo.title || '');
      setSeoDesc(art.seo.description || '');
      setSeoKeywords(art.seo.keywords?.join(', ') || '');
    }
  };

  // 可在渲染期间调用：键变化时回填一次
  const hydrate = (key: string, art: AdminArticle) => {
    if (hydratedKey === key) return;
    setHydratedKey(key);
    applyArticle(art);
  };

  const replaceWith = (key: string, art: AdminArticle) => {
    setHydratedKey(key);
    applyArticle(art);
  };

  const autoSlug = () => {
    if (!slug && title) {
      const generated = title
        .toLowerCase()
        .replace(/[^a-z0-9]+/g, '-')
        .replace(/^-|-$/g, '');
      if (generated.length >= 4) {
        setSlug(generated);
      }
    }
  };

  const addTag = (tagName: string): AddTagResult => {
    const trimmed = tagName.trim();
    if (!trimmed) return 'skipped';
    if (tags.includes(trimmed)) return 'skipped';
    if (tags.length >= MAX_TAGS) return 'limit';
    setTags([...tags, trimmed]);
    setNewTagInput('');
    return 'added';
  };

  const removeTag = (tagName: string) => {
    setTags(tags.filter(t => t !== tagName));
  };

  const setCover = (item: MediaItem) => {
    setCoverMediaId(item.id);
    setCoverMediaUrl(item.thumbnailUrl || item.url);
  };

  const clearCover = () => {
    setCoverMediaId(undefined);
    setCoverMediaUrl(null);
  };

  const insertMedia = (item: MediaItem) => {
    let snippet = `\n![${item.originalFilename}](media://${item.id})\n`;
    if (item.type === 'VIDEO') {
      snippet = `\n:::video{${item.id}}:::\n`;
    } else if (item.type === 'AUDIO') {
      snippet = `\n:::audio{${item.id}}:::\n`;
    }
    setBodyMarkdown(prev => prev + snippet);
  };

  const toPayload = (): ArticleDraftPayload => {
    const keywordsArr = seoKeywords
      .split(/[,，]/)
      .map(s => s.trim())
      .filter(Boolean);
    return {
      title: title.trim(),
      slug: slug.trim() || undefined,
      summary: summary.trim() || undefined,
      bodyMarkdown,
      columnId,
      tagNames: tags,
      coverMediaId,
      accessPolicy,
      seo: {
        title: seoTitle.trim() || undefined,
        description: seoDesc.trim() || undefined,
        keywords: keywordsArr.length > 0 ? keywordsArr : undefined,
      },
    };
  };

  return {
    title,
    setTitle,
    slug,
    setSlug,
    summary,
    setSummary,
    bodyMarkdown,
    setBodyMarkdown,
    columnId,
    setColumnId,
    tags,
    newTagInput,
    setNewTagInput,
    coverMediaId,
    coverMediaUrl,
    accessPolicy,
    setAccessPolicy,
    expectedVersion,
    setExpectedVersion,
    seoTitle,
    setSeoTitle,
    seoDesc,
    setSeoDesc,
    seoKeywords,
    setSeoKeywords,
    hydratedKey,
    hydrate,
    replaceWith,
    autoSlug,
    addTag,
    removeTag,
    setCover,
    clearCover,
    insertMedia,
    toPayload,
  };
}

export type ArticleForm = ReturnType<typeof useArticleForm>;
