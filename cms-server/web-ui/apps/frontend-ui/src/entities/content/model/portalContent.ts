import type { ShowcaseArticle, TopicItem, CarouselSlide } from './demoData';

export interface PortalArticleSource {
  slug: string;
  title: string;
  summary: string;
  columnCode: string;
  tags: Array<{ id: number; name: string }>;
  publishedAt: string;
  views: number;
  accessPolicy: 'FREE' | 'SUBSCRIBED';
  coverMediaUrl: string | null;
  banner?: boolean | null;
}

export interface PortalHomepageModuleSource {
  type: string;
  columnCode?: string | null;
  items: PortalArticleSource[];
}

export interface PortalHomepageSource {
  modules: PortalHomepageModuleSource[];
}

export interface PortalNavigationNodeSource {
  code: string;
  name: string;
  children?: PortalNavigationNodeSource[];
}

export interface PortalHomepagePresentation {
  featuredArticle: ShowcaseArticle | null;
  feedArticles: ShowcaseArticle[];
  hotArticles: ShowcaseArticle[];
  slides: CarouselSlide[];
  topics: TopicItem[];
  articleCount: number;
}

const shortDate = new Intl.DateTimeFormat('zh-CN', {
  year: 'numeric',
  month: 'short',
  day: 'numeric',
});

export function toPortalArticle(
  source: PortalArticleSource,
  columnName: string = source.columnCode
): ShowcaseArticle {
  return {
    id: source.slug,
    slug: source.slug,
    title: source.title,
    category: columnName,
    summary: source.summary,
    image: source.coverMediaUrl ?? '',
    time: shortDate.format(new Date(source.publishedAt)),
    hot: source.views,
    publishedAt: source.publishedAt,
    columnCode: source.columnCode,
    tags: source.tags?.map(tag => tag.name) ?? [],
    accessPolicy: source.accessPolicy,
  };
}

export function toPortalArticles(
  sources: PortalArticleSource[],
  columnName: (code: string) => string = code => code
): ShowcaseArticle[] {
  return sources.map(source => toPortalArticle(source, columnName(source.columnCode)));
}

function toSlide(article: ShowcaseArticle): CarouselSlide {
  return {
    id: article.slug,
    slug: article.slug,
    title: article.title,
    category: article.category,
    summary: article.summary,
    image: article.image,
    meta: `${article.category} · ${article.time} · ${article.hot} 次阅读`,
  };
}

const topicTones: TopicItem['tone'][] = ['coral', 'blue', 'green', 'amber'];

export function toPortalTopics(
  navigation: PortalNavigationNodeSource[]
): TopicItem[] {
  return navigation.slice(0, 4).map((node, index) => ({
    name: node.name,
    updateText: node.children?.length ? `${node.children.length} 个子栏目` : '查看该栏目最新文章',
    tone: topicTones[index % topicTones.length],
  }));
}

export function buildHomepagePresentation(
  homepage: PortalHomepageSource | undefined,
  navigation: PortalNavigationNodeSource[],
  columnName: (code: string) => string = code => code
): PortalHomepagePresentation {
  const topics = toPortalTopics(navigation);
  const seen = new Set<string>();
  const articles: ShowcaseArticle[] = [];

  for (const module of homepage?.modules ?? []) {
    for (const source of module.items) {
      if (!seen.has(source.slug)) {
        seen.add(source.slug);
        articles.push(toPortalArticle(source, columnName(source.columnCode)));
      }
    }
  }

  const featuredArticle = articles[0] ?? null;
  const feedArticles = articles.slice(1);
  const hotArticles = [...articles].sort((left, right) => right.hot - left.hot).slice(0, 3);
  const slides = feedArticles.slice(0, 4).map(toSlide);

  return {
    featuredArticle,
    feedArticles,
    hotArticles,
    slides,
    topics,
    articleCount: articles.length,
  };
}
