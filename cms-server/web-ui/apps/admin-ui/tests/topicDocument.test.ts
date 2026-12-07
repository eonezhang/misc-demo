import { describe, expect, it } from 'vitest';
import { addSection, duplicateSection, emptyTopicDocument, moveSection, removeSection, updateBlock } from '../src/pages/topic-editor/model/topicDocument';

describe('topic document workspace', () => {
  it('adds, immutably updates and orders sections without reusing keys', () => {
    const initial = addSection(addSection(emptyTopicDocument(), 'HERO'), 'RICH_TEXT');
    const originalFirst = initial.sections[0];
    const changed = updateBlock(initial, originalFirst.primary!.key, { title: '春季专题' });
    expect(changed.sections[0].primary?.title).toBe('春季专题');
    expect(initial.sections[0].primary?.title).toBe('');
    const duplicate = duplicateSection(changed, originalFirst.key);
    expect(duplicate.sections).toHaveLength(3);
    expect(duplicate.sections[1].key).not.toBe(originalFirst.key);
    expect(duplicate.sections[1].primary?.key).not.toBe(originalFirst.primary?.key);
    const moved = moveSection(duplicate, duplicate.sections[2].key, -2);
    expect(moved.sections[0].primary?.type).toBe('RICH_TEXT');
    expect(removeSection(moved, moved.sections[0].key).sections).toHaveLength(2);
  });

  it('preserves a split section when a block field changes', () => {
    const initial = addSection(emptyTopicDocument(), 'MEDIA');
    const secondary = { ...initial.sections[0].primary!, key: crypto.randomUUID(), type: 'RICH_TEXT' as const };
    const split = { ...initial, sections: [{ ...initial.sections[0], layout: 'SPLIT' as const, secondary }] };
    const changed = updateBlock(split, split.sections[0].primary!.key, { heading: '现场影像' });
    expect(changed.sections[0].layout).toBe('SPLIT');
    expect(changed.sections[0].secondary).toBe(split.sections[0].secondary);
  });
});
