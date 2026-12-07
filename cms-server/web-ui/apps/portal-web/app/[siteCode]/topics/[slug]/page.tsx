import type { Metadata } from 'next';
import Link from 'next/link';
import '@cms/components/topic.css';
import { JsonLd } from '@/components/JsonLd';
import { TopicContent } from '@/components/TopicContent';
import { getSiteConfig, getTopic } from '@/lib/api';
import { rethrowAsNotFound } from '@/lib/notFound';
import { siteBaseUrl } from '@/lib/seo';
import { topicBreadcrumbJsonLd, topicJsonLd, topicMetadata } from '@/lib/topicSeo';
import type { PublicSiteConfigResponse, PublicTopicView } from '@/lib/types';

export const revalidate = 300;

type TopicPageProps = { params: Promise<{ siteCode: string; slug: string }> };
type TopicPageData = { topic: PublicTopicView; config: PublicSiteConfigResponse };

async function loadTopicPageData(siteCode: string, slug: string): Promise<TopicPageData> {
  try {
    const [topic, config] = await Promise.all([getTopic(siteCode, slug), getSiteConfig(siteCode)]);
    return { topic, config };
  } catch (error) {
    return rethrowAsNotFound(error);
  }
}

// oxlint-disable-next-line react/only-export-components -- Next.js 要求页面同时导出 generateMetadata。
export async function generateMetadata({ params }: TopicPageProps): Promise<Metadata> {
  const { siteCode, slug } = await params;
  const { topic, config } = await loadTopicPageData(siteCode, slug);
  return topicMetadata(topic, siteBaseUrl(config));
}

/** 动态 slug 由请求解析；不预枚举尚未创建的专题。 */
export default async function TopicDetailPage({ params }: TopicPageProps) {
  const { siteCode, slug } = await params;
  const { topic, config } = await loadTopicPageData(siteCode, slug);
  const base = siteBaseUrl(config);
  return (
    <div className="shell page-shell">
      <JsonLd data={topicJsonLd(topic, base, config.values.siteName)} />
      <JsonLd data={topicBreadcrumbJsonLd(topic, base)} />
      <nav aria-label="面包屑" className="mb-[calc(var(--spacing)*30)] flex flex-wrap items-center gap-[var(--spacing-10)] text-xs text-ink-tertiary">
        <Link href="/" className="transition-colors hover:text-accent">首页</Link>
        <span aria-hidden="true">/</span>
        <span aria-current="page" className="font-medium text-ink">{topic.title}</span>
      </nav>
      <article aria-label={topic.title}>
        <TopicContent topic={topic} />
      </article>
    </div>
  );
}
