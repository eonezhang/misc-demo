import type { TopicBlock, TopicBlockType, TopicDocument, TopicSection } from '../../../entities/topic/model/types';

export const newKey = (): string => crypto.randomUUID();

export function createBlock(type: TopicBlockType, key = newKey()): TopicBlock {
  const base = { key, type };
  if (type === 'HERO') return { ...base, eyebrow: '', title: '', description: '', imageMediaId: null, imageAlt: '', links: [], alignment: 'LEFT' };
  if (type === 'RICH_TEXT') return { ...base, heading: '', bodyMarkdown: '' };
  if (type === 'MEDIA') return { ...base, heading: '', items: [], display: 'GRID' };
  if (type === 'ARTICLE_LIST') return { ...base, heading: '', description: '', articleIds: [], layout: 'GRID' };
  if (type === 'PROMOTION') return { ...base, heading: '', cards: [] };
  return { ...base, heading: '', description: '', links: [], alignment: 'LEFT' };
}

export function emptyTopicDocument(): TopicDocument {
  return { title: '', slug: '', summary: '', coverMediaId: null, presentation: { theme: 'SITE_DEFAULT', width: 'NORMAL' }, sections: [], seo: { title: '', description: '', keywords: [], shareImageMediaId: null } };
}

export function topicDocumentOf(value: Partial<TopicDocument>): TopicDocument {
  const empty = emptyTopicDocument();
  return { ...empty, ...value, presentation: { ...empty.presentation, ...value.presentation }, seo: { ...empty.seo, ...value.seo }, sections: structuredClone(value.sections ?? []) };
}

export function addSection(document: TopicDocument, type: TopicBlockType): TopicDocument {
  const section: TopicSection = { key: newKey(), layout: 'SINGLE', primary: createBlock(type), secondary: null };
  return { ...document, sections: [...document.sections, section] };
}

export function updateSection(document: TopicDocument, key: string, patch: Partial<TopicSection>): TopicDocument {
  return { ...document, sections: document.sections.map(section => section.key === key ? { ...section, ...patch } : section) };
}

export function updateBlock(document: TopicDocument, key: string, patch: Partial<TopicBlock>): TopicDocument {
  return { ...document, sections: document.sections.map(section => ({
    ...section,
    primary: section.primary?.key === key ? { ...section.primary, ...patch } : section.primary,
    secondary: section.secondary?.key === key ? { ...section.secondary, ...patch } : section.secondary,
  })) };
}

function reorder<T>(items: T[], index: number, delta: number): T[] {
  const target = index + delta;
  if (target < 0 || target >= items.length) return items;
  const result = [...items];
  [result[index], result[target]] = [result[target], result[index]];
  return result;
}

export function moveSection(document: TopicDocument, key: string, delta: number): TopicDocument {
  const index = document.sections.findIndex(section => section.key === key);
  return index < 0 ? document : { ...document, sections: reorder(document.sections, index, delta) };
}

export function duplicateSection(document: TopicDocument, key: string): TopicDocument {
  const index = document.sections.findIndex(section => section.key === key);
  if (index < 0) return document;
  const original = document.sections[index];
  const copy: TopicSection = { ...structuredClone(original), key: newKey(), primary: original.primary ? { ...structuredClone(original.primary), key: newKey() } : null, secondary: original.secondary ? { ...structuredClone(original.secondary), key: newKey() } : null };
  const sections = [...document.sections];
  sections.splice(index + 1, 0, copy);
  return { ...document, sections };
}

export function removeSection(document: TopicDocument, key: string): TopicDocument {
  return { ...document, sections: document.sections.filter(section => section.key !== key) };
}

export function documentFingerprint(document: TopicDocument): string {
  return JSON.stringify(document);
}
