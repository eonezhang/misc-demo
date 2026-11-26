import { ArrowRight } from "lucide-react";
import Link from "next/link";

import { Eyebrow } from "@/components/ui/Eyebrow";
import type { HomepageTopic } from "@/lib/homepage";
import { cn } from "@/lib/cn";

type TopicStripProps = {
  topics: HomepageTopic[];
};

const toneStyles: Record<HomepageTopic["tone"], string> = {
  amber: "bg-aux-apricot text-aux-apricot-ink hover:bg-aux-apricot/90",
  coral: "bg-aux-pink text-aux-pink-ink hover:bg-aux-pink/90",
  blue: "bg-aux-blue text-aux-blue-ink hover:bg-aux-blue/90",
  green: "bg-aux-mint text-aux-mint-ink hover:bg-aux-mint/90",
};

export function TopicStrip({ topics }: TopicStripProps) {
  if (topics.length === 0) return null;

  return (
    <section id="topics" className="border-t border-border-subtle py-[var(--spacing-56)]" aria-labelledby="topic-title">
      <div className="mb-[var(--spacing-28)] flex items-end justify-between gap-[var(--spacing-24)]">
        <div>
          <Eyebrow>Quick topics</Eyebrow>
          <h2 id="topic-title" className="text-section font-bold text-ink">
            从这里开始逛
          </h2>
        </div>
        <Link
          href="#latest-content"
          className="inline-flex items-center gap-[var(--spacing-4)] text-md font-semibold text-ink-secondary transition-colors select-none hover:text-accent"
        >
          查看全部内容
          <ArrowRight className="size-[var(--icon-size-xs)]" aria-hidden="true" />
        </Link>
      </div>

      <div className="grid grid-cols-2 gap-[var(--spacing-10)] sm:gap-[var(--spacing-14)] lg:grid-cols-4">
        {topics.map((topic) => (
          <article
            key={topic.code}
            id={topic.id}
            className={cn(
              "min-h-[calc(var(--spacing)*106)] overflow-hidden rounded-[calc(var(--spacing)*18)] border border-transparent transition-transform duration-base hover:-translate-y-[calc(var(--spacing)*3)] sm:min-h-[calc(var(--spacing)*118)]",
              toneStyles[topic.tone],
            )}
          >
            <Link
              href="#latest-content"
              className="flex h-full min-h-[inherit] flex-col justify-between p-[calc(var(--spacing)*17)] select-none sm:p-[calc(var(--spacing)*22)]"
            >
              <span className="text-lg font-bold sm:text-[var(--spacing-18)]">{topic.name}</span>
              <small className="text-sm">查看该栏目 {topic.articleCount} 篇内容</small>
            </Link>
          </article>
        ))}
      </div>
    </section>
  );
}
