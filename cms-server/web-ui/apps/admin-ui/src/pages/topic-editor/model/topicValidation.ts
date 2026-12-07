import type { TopicBlock, TopicDocument } from '../../../entities/topic';

export interface TopicValidationError {
  message: string;
  fieldId: string;
  blockKey?: string;
}

const blockFieldId = (block: TopicBlock, field: string) => `topic-block-${block.key}-${field}`;

function blockError(block: TopicBlock, field: string, label: string): TopicValidationError {
  return { message: `请填写${label}`, fieldId: blockFieldId(block, field), blockKey: block.key };
}

export function validateTopicSubmission(document: TopicDocument): TopicValidationError | null {
  if (!document.title.trim()) return { message: '请填写专题标题', fieldId: 'topic-title' };
  if (!document.slug?.trim()) return { message: '请填写 Slug', fieldId: 'topic-slug' };
  if (!document.sections.length) return { message: '请至少添加一个内容块', fieldId: 'topic-add-block' };
  for (const section of document.sections) {
    for (const block of [section.primary, section.secondary]) {
      if (!block) continue;
      if (block.type === 'HERO' && !block.title?.trim()) return blockError(block, 'title', '主标题');
      if (block.type === 'RICH_TEXT' && !block.bodyMarkdown?.trim()) return blockError(block, 'bodyMarkdown', 'Markdown 正文');
      if (block.type === 'MEDIA' && !block.items?.length) return blockError(block, 'items', '至少一项媒体');
      if (block.type === 'ARTICLE_LIST' && !block.articleIds?.length) return blockError(block, 'articleIds', '至少一篇站内文章');
      if (block.type === 'PROMOTION' && !block.cards?.length) return blockError(block, 'cards', '至少一张推广卡');
      if (block.type === 'ACTION_GROUP' && !block.links?.length) return blockError(block, 'links', '至少一个行动链接');
    }
  }
  return null;
}
