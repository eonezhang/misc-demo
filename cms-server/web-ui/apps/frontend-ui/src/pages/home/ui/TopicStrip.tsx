import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';
import { Eyebrow } from '../../../shared/ui';
import { TOPICS, type TopicItem } from '../model/mockData';
import { cn } from '../../../lib/cn';

interface TopicStripProps {
  topics?: TopicItem[];
}

const toneStyles: Record<TopicItem['tone'], string> = {
  amber: 'bg-aux-apricot text-aux-apricot-ink hover:bg-aux-apricot/90',
  coral: 'bg-aux-pink text-aux-pink-ink hover:bg-aux-pink/90',
  blue: 'bg-aux-blue text-aux-blue-ink hover:bg-aux-blue/90',
  green: 'bg-aux-mint text-aux-mint-ink hover:bg-aux-mint/90',
};

export const TopicStrip: React.FC<TopicStripProps> = ({ topics = TOPICS }) => {
  return (
    <section className="py-[var(--spacing-56)] border-t border-border-subtle" aria-labelledby="topicTitle">
      <div className="flex items-end justify-between gap-[var(--spacing-24)] mb-[var(--spacing-28)]">
        <div>
          <Eyebrow>Quick topics</Eyebrow>
          <h2 id="topicTitle" className="text-section font-bold text-ink">
            从这里开始逛
          </h2>
        </div>
        <Link
          to="/category"
          className="inline-flex items-center gap-[var(--spacing-4)] text-md font-semibold text-ink-secondary hover:text-accent transition-colors select-none"
        >
          查看全部分类
          <ArrowRight className="size-[calc(var(--spacing)*16)]" strokeWidth={2} aria-hidden="true" />
        </Link>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-[var(--spacing-10)] sm:gap-[var(--spacing-14)]">
        {topics.map(topic => (
          <Link
            key={topic.name}
            to={`/category?name=${encodeURIComponent(topic.name)}`}
            className={cn(
              'flex flex-col justify-between min-h-[calc(var(--spacing)*106)] sm:min-h-[calc(var(--spacing)*118)] p-[calc(var(--spacing)*17)] sm:p-[calc(var(--spacing)*22)] rounded-[calc(var(--spacing)*18)] border border-transparent transition-[transform,background-color] duration-base hover:-translate-y-[calc(var(--spacing)*-3)] select-none',
              toneStyles[topic.tone]
            )}
          >
            <span className="text-lg sm:text-[var(--spacing-18)] font-bold tracking-snug">{topic.name}</span>
            <small className="text-sm">{topic.updateText}</small>
          </Link>
        ))}
      </div>
    </section>
  );
};
