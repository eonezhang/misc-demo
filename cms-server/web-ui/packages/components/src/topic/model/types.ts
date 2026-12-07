import type { AnchorHTMLAttributes, ComponentType, ReactNode } from 'react';

export type TopicBlockType = 'HERO' | 'RICH_TEXT' | 'MEDIA' | 'ARTICLE_LIST' | 'PROMOTION' | 'ACTION_GROUP';
export interface PublicTopicLink { label: string; target: string }
export interface PublicArticleCard { slug: string; title: string; summary?: string | null; publishedAt?: string | null; coverMediaUrl?: string | null }
export interface PublicTopicMedia { kind?: string | null; url?: string | null; alt?: string | null; caption?: string | null; link?: PublicTopicLink | null }
export interface PublicTopicBlock {
  key: string;
  type: TopicBlockType | string;
  eyebrow?: string | null;
  title?: string | null;
  heading?: string | null;
  description?: string | null;
  imageUrl?: string | null;
  imageAlt?: string | null;
  bodyHtml?: string | null;
  alignment?: string | null;
  display?: string | null;
  layout?: string | null;
  links?: PublicTopicLink[];
  articles?: PublicArticleCard[];
  items?: PublicTopicMedia[];
  cards?: { title: string; description?: string | null; imageUrl?: string | null; alt?: string | null; displayPrice?: string | null; link?: PublicTopicLink | null }[];
}
export interface PublicTopicSection { key: string; layout: 'SINGLE' | 'SPLIT' | string; background?: 'DEFAULT' | 'MUTED' | 'ACCENT_SOFT'; primary?: PublicTopicBlock | null; secondary?: PublicTopicBlock | null }
export interface PublicTopicView {
  id: number;
  slug: string;
  title: string;
  summary?: string | null;
  coverMediaUrl?: string | null;
  publishedAt?: string | null;
  presentation?: { theme?: string | null; width?: string | null };
  sections: PublicTopicSection[];
  seo: { effectiveTitle: string; effectiveDescription?: string | null; keywords: string[]; shareImageUrl?: string | null };
}
export interface PublicTopicSummary { id: number; slug: string; title: string; summary?: string | null; coverMediaUrl?: string | null; publishedAt: string }
export type TopicLinkComponent = ComponentType<{ href: string; children: ReactNode } & Omit<AnchorHTMLAttributes<HTMLAnchorElement>, 'href'>>;
