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
    <section className="py-[48px] border-t border-border-subtle" aria-labelledby="topicTitle">
      <div className="flex items-end justify-between gap-4 mb-[28px]">
        <div>
          <Eyebrow>Explore</Eyebrow>
          <h2 id="topicTitle" className="text-2xl sm:text-[28px] font-bold text-ink">
            探索不同栏目
          </h2>
        </div>
        <Link
          to="/columns"
          className="inline-flex items-center gap-1 text-sm font-semibold text-ink-secondary hover:text-accent transition-colors select-none"
        >
          查看全部栏目
          <ArrowRight className="size-[16px]" strokeWidth={2} aria-hidden="true" />
        </Link>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-[14px]">
        {topics.map(topic => (
          <Link
            key={topic.name}
            to={`/columns`}
            className={cn(
              'flex flex-col justify-between min-h-[118px] p-[22px] rounded-[18px] border border-transparent transition-all duration-200 hover:-translate-y-[3px] select-none shadow-sm',
              toneStyles[topic.tone]
            )}
          >
            <span className="text-lg font-bold tracking-tight">{topic.name}</span>
            <small className="text-xs opacity-80">{topic.updateText}</small>
          </Link>
        ))}
      </div>
    </section>
  );
};
