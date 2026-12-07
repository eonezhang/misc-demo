import type { PublicTopicView } from '@cms/components';

export type TopicPublicationState = 'NOT_PUBLISHED' | 'PUBLISHED' | 'WITHDRAWN';
export type TopicReviewState = 'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED';
export type TopicBlockType = 'HERO' | 'RICH_TEXT' | 'MEDIA' | 'ARTICLE_LIST' | 'PROMOTION' | 'ACTION_GROUP';
export interface TopicLink { label: string; target: string }
export interface TopicSeo { title?: string | null; description?: string | null; keywords?: string[]; shareImageMediaId?: number | null }
export interface TopicPresentation { theme?: string | null; width?: string | null }
export interface TopicMediaItem { mediaId: number | null; alt: string; caption: string; link: TopicLink | null }
export interface PromotionCard { title: string; description: string; mediaId: number | null; alt: string; displayPrice: string; link: TopicLink | null }
export interface TopicBlock {
  key: string;
  type: TopicBlockType;
  eyebrow?: string;
  title?: string;
  heading?: string;
  description?: string;
  imageMediaId?: number | null;
  imageAlt?: string;
  bodyMarkdown?: string;
  bodyHtml?: string;
  alignment?: string;
  display?: string;
  layout?: string;
  links?: TopicLink[];
  articleIds?: number[];
  items?: TopicMediaItem[];
  cards?: PromotionCard[];
}
export interface TopicSection { key: string; layout: 'SINGLE' | 'SPLIT'; primary: TopicBlock | null; secondary: TopicBlock | null; background?: 'DEFAULT' | 'MUTED' | 'ACCENT_SOFT' }
export interface TopicDocument {
  title: string;
  slug?: string;
  summary: string;
  coverMediaId?: number | null;
  presentation: TopicPresentation;
  sections: TopicSection[];
  seo: TopicSeo;
}
export interface TopicWarning { code: string; message?: string; referenceId?: number | null }
export interface AdminTopic extends TopicDocument {
  id: number;
  publicationState: TopicPublicationState;
  reviewState: TopicReviewState;
  version: number;
  authorId: number;
  authorUsername: string | null;
  createdAt: string;
  updatedAt: string;
  publishedAt?: string | null;
  publishAt?: string | null;
  submittedBy?: number | null;
  submittedAt?: string | null;
  submissionNote?: string | null;
  active: boolean;
  publishedContent?: TopicDocument | null;
  warnings: TopicWarning[];
}
export type TopicPayload = TopicDocument & { expectedVersion?: number };
export interface TopicListParams { siteCode: string; query?: string; publicationState?: TopicPublicationState; reviewState?: TopicReviewState; page?: number; size?: number }
export interface TopicArticleCandidate { id: number; title: string }
export interface TopicArticleCandidateParams { siteCode: string; q?: string; page?: number; size?: number }
export interface TopicRef { siteCode: string; topicId: number }
export interface TopicReviewRecord { id: number; revisionId: number; revisionVersion: number; actorId: number; conclusion: string; reason?: string | null; publicationType?: string | null; createdAt: string }
export type TopicBlockChange = 'ADDED' | 'REMOVED' | 'MOVED' | 'CONTENT_AND_REFERENCES';
export interface TopicDiff {
  titleChanged: boolean;
  seoChanged: boolean;
  sectionCountBefore: number;
  sectionCountAfter: number;
  sectionOrderBefore: string[];
  sectionOrderAfter: string[];
  blocks: Array<{ key: string; type: TopicBlockType; position: string; change: TopicBlockChange }>;
  published?: TopicDocument | null;
  revision: TopicDocument;
}
export type TopicPreview = PublicTopicView;
