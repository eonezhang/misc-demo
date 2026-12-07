import React from 'react';
import { Link, useParams } from 'react-router-dom';
import { skipToken } from '@reduxjs/toolkit/query';
import { TopicRenderer, type TopicLinkComponent } from '@cms/components';
import { useGetTopicQuery } from '../../../entities/topic';
import { useCurrentSite } from '../../../entities/site';
import { errorMessage, isApiError } from '../../../shared/api';
import { useDocumentTitle } from '../../../shared/lib';
import { LoadingState, StatePanel } from '../../../shared/ui';
import { formatPublishedAt } from '../../../entities/article';

const RouterLink: TopicLinkComponent = ({ href, children, ...props }) => (
  <Link to={href} {...props}>{children}</Link>
);

export const TopicDetailPage: React.FC = () => {
  const { siteCode, config } = useCurrentSite();
  const { slug } = useParams<{ slug: string }>();
  const query = useGetTopicQuery(slug ? { siteCode, slug } : skipToken);
  const topic = query.currentData;
  useDocumentTitle(topic ? `${topic.seo.effectiveTitle || topic.title} — ${config.siteName || siteCode}` : null);

  if (!slug) return <StatePanel title="未指定专题标识" />;
  if (query.isFetching && !topic) return <LoadingState message="正在加载专题" />;
  if (query.isError) {
    const missing = isApiError(query.error) && query.error.status === 404;
    return <StatePanel
      title={missing ? '专题不存在或已撤回' : '专题暂时无法加载'}
      description={missing ? '请返回首页阅读其他内容。' : errorMessage(query.error, '请稍后重试')}
      tone={missing ? 'neutral' : 'danger'}
      action={<Link to="/" className="text-accent underline">返回首页</Link>}
    />;
  }
  if (!topic) return null;

  const hasHeroTitle = topic.sections.some(section =>
    [section.primary, section.secondary].some(block => block?.type === 'HERO' && Boolean(block.title))
  );
  const publishedAt = formatPublishedAt(topic.publishedAt, 'long');
  return <article className="shell py-[calc(var(--spacing)*32)]" aria-label={topic.title}>
    <header className="mb-[calc(var(--spacing)*32)] max-w-3xl">
      {hasHeroTitle ? <p className="text-xs font-semibold tracking-widest text-ink-tertiary">专题</p> : <h1 className="font-display text-fluid-hero">{topic.title}</h1>}
      {topic.summary ? <p className="mt-[var(--spacing-16)] text-hero-summary text-ink-secondary">{topic.summary}</p> : null}
      {publishedAt ? <time className="mt-[var(--spacing-16)] block text-xs text-ink-tertiary" dateTime={topic.publishedAt ?? undefined}>{publishedAt}</time> : null}
    </header>
    <TopicRenderer topic={topic} LinkComponent={RouterLink} />
  </article>;
};
