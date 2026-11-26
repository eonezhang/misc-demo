/**
 * 首页模块的展示逻辑：模块标题与锚点只由公开 API 的模块/导航数据决定。
 * 纯函数，便于用 node:test 覆盖；页面层只负责排版。
 */

import type {
  AccessPolicy,
  HomepageModule,
  NavigationNode,
  PublicArticleSummary,
} from "@/lib/types";

const TYPE_LABELS: Readonly<Record<string, string>> = {
  FEATURED: "精选",
  COLUMN: "栏目内容",
  LATEST: "最新发布",
};

const FALLBACK_TYPE_LABEL = "内容模块";

/** 在导航树中按栏目编码查名称；找不到返回 null。 */
export function findNavigationName(nodes: readonly NavigationNode[], code: string): string | null {
  for (const node of nodes) {
    if (node.code === code) {
      return node.name;
    }
    const childName = findNavigationName(node.children, code);
    if (childName) {
      return childName;
    }
  }
  return null;
}

/**
 * 模块标题：优先用导航里的栏目名称（含子栏目），否则用稳定的类型标签。
 * 类型标签是 UI 文案，不是站点数据。
 */
export function moduleTitle(
  module: Pick<HomepageModule, "type" | "columnCode">,
  navigation: readonly NavigationNode[],
): string {
  const columnCode = module.columnCode?.trim();
  if (columnCode) {
    const columnName = findNavigationName(navigation, columnCode);
    if (columnName) {
      return columnName;
    }
  }
  return TYPE_LABELS[module.type] ?? FALLBACK_TYPE_LABEL;
}

/**
 * 模块锚点：有栏目编码时严格使用 module-{columnCode}，让页头导航的
 * /#module-{columnCode} 能定位；没有栏目编码时退回类型 + 序号，保持稳定且唯一。
 */
export function moduleAnchorId(
  module: Pick<HomepageModule, "type" | "columnCode">,
  index: number,
): string {
  const columnCode = module.columnCode?.trim();
  if (columnCode) {
    return "module-" + columnCode;
  }
  const type = module.type?.trim().toLowerCase() || "section";
  return "module-" + type + "-" + index;
}

/** 页头导航链接：本应用只存在首页模块锚点，不生成会 404 的栏目/列表链接。 */
export function moduleHref(columnCode: string): string {
  return "/#module-" + columnCode;
}

/**
 * 卡片展示所需的公开字段。阅读数（views）刻意不在其中：ISR 下该数字低于
 * 真实读者数，v1 不呈现；更重要的是 ArticleCard 是客户端组件，传整份摘要
 * 会把 views 序列化进页面 HTML。
 */
export type CardArticle = {
  slug: string;
  title: string;
  summary: string;
  columnCode: string | null;
  tags: ReadonlyArray<{ id: number; name: string }>;
  publishedAt: string;
  accessPolicy: AccessPolicy;
  coverMediaUrl: string | null;
};

export type HomepageFeedArticle = CardArticle & {
  columnLabel: string;
};

export type TopicTone = "amber" | "coral" | "blue" | "green";

export type HomepageTopic = {
  id: string;
  code: string;
  name: string;
  articleCount: number;
  tone: TopicTone;
};

export type HomepageViewModel = {
  featuredArticle: HomepageFeedArticle | null;
  slides: HomepageFeedArticle[];
  topics: HomepageTopic[];
  feedArticles: HomepageFeedArticle[];
  articleCount: number;
};

const TOPIC_TONES: readonly TopicTone[] = ["amber", "coral", "blue", "green"];

/** 把首页模块项裁剪成卡片字段，避免服务端专属字段进入客户端载荷。 */
export function toCardArticle(article: PublicArticleSummary): CardArticle {
  return {
    slug: article.slug,
    title: article.title,
    summary: article.summary,
    columnCode: article.columnCode,
    tags: article.tags,
    publishedAt: article.publishedAt,
    accessPolicy: article.accessPolicy,
    coverMediaUrl: article.coverMediaUrl,
  };
}

function toFeedArticle(
  article: PublicArticleSummary,
  navigation: readonly NavigationNode[],
): HomepageFeedArticle {
  const columnLabel = article.columnCode
    ? findNavigationName(navigation, article.columnCode) ?? article.columnCode
    : "最新内容";
  return { ...toCardArticle(article), columnLabel };
}

function uniqueArticles(articles: readonly PublicArticleSummary[]): PublicArticleSummary[] {
  const unique = new Map<string, PublicArticleSummary>();
  for (const article of articles) {
    if (!unique.has(article.slug)) {
      unique.set(article.slug, article);
    }
  }
  return [...unique.values()];
}

/** 将 API 模块编排转换为读者门户的 Hero / 精选 / 栏目 / 内容流结构。 */
export function buildHomepageView(
  modules: readonly HomepageModule[],
  navigation: readonly NavigationNode[],
): HomepageViewModel {
  const populatedModules = modules.filter((module) => module.items.length > 0);
  const allArticles = uniqueArticles(populatedModules.flatMap((module) => module.items));
  const featuredModule = populatedModules.find((module) => module.type === "FEATURED");
  const latestModule = populatedModules.find((module) => module.type === "LATEST");
  const featuredSource = featuredModule?.items ?? [];
  const heroSource =
    featuredSource.find((article) => article.banner) ?? featuredSource[0] ?? allArticles[0] ?? null;

  const slideSources = uniqueArticles([
    ...featuredSource,
    ...(latestModule?.items ?? []),
    ...allArticles,
  ]).filter((article) => article.slug !== heroSource?.slug);

  const feedArticles = allArticles
    .map((article) => ({ article, publishedAt: Date.parse(article.publishedAt) }))
    .sort((left, right) => right.publishedAt - left.publishedAt)
    .map(({ article }) => toFeedArticle(article, navigation));

  const topics: HomepageTopic[] = [];
  const topicCodes = new Set<string>();
  populatedModules.forEach((module, index) => {
    const code = module.columnCode?.trim();
    if (!code || topicCodes.has(code)) {
      return;
    }
    topicCodes.add(code);
    topics.push({
      id: moduleAnchorId(module, index),
      code,
      name: moduleTitle(module, navigation),
      articleCount: module.items.length,
      tone: TOPIC_TONES[topics.length % TOPIC_TONES.length],
    });
  });

  return {
    featuredArticle: heroSource ? toFeedArticle(heroSource, navigation) : null,
    slides: slideSources.slice(0, 4).map((article) => toFeedArticle(article, navigation)),
    topics,
    feedArticles,
    articleCount: allArticles.length,
  };
}
