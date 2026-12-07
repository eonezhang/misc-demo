import Link from 'next/link';
import { TopicRenderer, type TopicLinkComponent } from '@cms/components';
import type { PublicTopicView } from '@/lib/types';
import { formatPublishedAt } from '@/lib/format';

const NextTopicLink: TopicLinkComponent = ({ href, children, ...props }) => (
  <Link href={href} {...props}>{children}</Link>
);

/** 共享渲染器输出完整服务端正文；这里仅适配 Next 链接，不添加客户端状态。 */
export function TopicContent({ topic }: { topic: PublicTopicView }) {
  const hasHeroTitle = topic.sections.some(section =>
    [section.primary, section.secondary].some(block => block?.type === 'HERO' && Boolean(block.title)),
  );
  const publishedAt = formatPublishedAt(topic.publishedAt, 'long');
  return (
    <>
      <header className="mb-[calc(var(--spacing)*36)] max-w-3xl">
        {hasHeroTitle ? (
          <p className="text-xs font-semibold tracking-widest text-ink-tertiary">专题</p>
        ) : (
          <h1 className="font-display text-fluid-hero text-ink">{topic.title}</h1>
        )}
        {topic.summary ? (
          <p className="mt-[var(--spacing-16)] text-hero-summary leading-loose text-ink-secondary">{topic.summary}</p>
        ) : null}
        {publishedAt ? (
          <time dateTime={topic.publishedAt ?? undefined} className="mt-[var(--spacing-16)] block text-xs text-ink-tertiary">
            {publishedAt}
          </time>
        ) : null}
      </header>
      <TopicRenderer topic={topic} LinkComponent={NextTopicLink} />
    </>
  );
}
