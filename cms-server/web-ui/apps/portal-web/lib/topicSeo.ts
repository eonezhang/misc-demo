import type { Metadata } from 'next';
import type { PublicTopicView } from '@/lib/types';
import { topicPath } from '@/lib/format';
import { nonBlank } from '@/lib/text';
import { withoutTrailingSlashes } from '@/lib/url';
import type { JsonLd } from '@/lib/seo';

type SeoTopic = Pick<PublicTopicView, 'slug' | 'title' | 'summary' | 'coverMediaUrl' | 'publishedAt' | 'seo'>;

function topicUrl(slug: string, base: string | null): string | null {
  const root = base ? withoutTrailingSlashes(base) : '';
  return root ? root + topicPath(slug) : null;
}

export function topicMetadata(topic: SeoTopic, base: string | null): Metadata {
  const title = nonBlank(topic.seo.effectiveTitle) ?? topic.title;
  const description = nonBlank(topic.seo.effectiveDescription) ?? nonBlank(topic.summary);
  const canonical = topicUrl(topic.slug, base);
  const image = topic.seo.shareImageUrl || topic.coverMediaUrl;
  return {
    title,
    ...(description ? { description } : {}),
    ...(topic.seo.keywords.length ? { keywords: topic.seo.keywords } : {}),
    ...(canonical ? { alternates: { canonical } } : {}),
    openGraph: {
      type: 'website',
      title,
      ...(description ? { description } : {}),
      ...(canonical ? { url: canonical } : {}),
      ...(image ? { images: [image] } : {}),
    },
  };
}

export function topicJsonLd(topic: SeoTopic, base: string | null, siteName: string | null = null): JsonLd {
  const title = nonBlank(topic.seo.effectiveTitle) ?? topic.title;
  const description = nonBlank(topic.seo.effectiveDescription) ?? nonBlank(topic.summary);
  const url = topicUrl(topic.slug, base);
  const root = base ? withoutTrailingSlashes(base) : null;
  const publisherName = nonBlank(siteName);
  const image = topic.seo.shareImageUrl || topic.coverMediaUrl;
  return {
    '@context': 'https://schema.org',
    '@type': 'WebPage',
    name: title,
    ...(description ? { description } : {}),
    ...(url ? { url } : {}),
    ...(topic.publishedAt ? { datePublished: topic.publishedAt, dateModified: topic.publishedAt } : {}),
    ...(publisherName ? { publisher: { '@type': 'Organization', name: publisherName, ...(root ? { url: root } : {}) } } : {}),
    ...(image ? { image: [image] } : {}),
    ...(topic.seo.keywords.length ? { keywords: topic.seo.keywords.join(', ') } : {}),
  };
}

export function topicBreadcrumbJsonLd(topic: SeoTopic, base: string | null): JsonLd {
  const url = topicUrl(topic.slug, base);
  const root = base ? withoutTrailingSlashes(base) : null;
  return {
    '@context': 'https://schema.org',
    '@type': 'BreadcrumbList',
    itemListElement: [
      { '@type': 'ListItem', position: 1, name: '首页', ...(root ? { item: root + '/' } : {}) },
      { '@type': 'ListItem', position: 2, name: topic.seo.effectiveTitle || topic.title, ...(url ? { item: url } : {}) },
    ],
  };
}
