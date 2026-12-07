/**
 * sitemap.xml / robots.txt 的纯函数部分。
 *
 * 这里不读环境变量、不发请求：route handler 负责取数据，本模块只负责
 * URL 拼接、XML 转义与分页决策，因此可以脱离 Next 运行时用 node:test 覆盖。
 */

import { articlePath, topicPath } from "@/lib/format";
import { withoutTrailingSlashes } from "@/lib/url";

export type SitemapArticle = {
  slug: string;
  /** ISO-8601 时间串（后端 Instant），直接作为 lastmod。 */
  publishedAt: string;
};

/** 公开摘要只暴露 slug 和发布时间；专题草稿与审核状态不会进入 sitemap。 */
export type SitemapTopic = SitemapArticle;

const SITEMAP_NAMESPACE = "http://www.sitemaps.org/schemas/sitemap/0.9";

/** sitemap 抓取时每页请求的文章数；backend 的公开列表接口按 page/size 分页。 */
export const SITEMAP_PAGE_SIZE = 50;

/** 分页抓取的硬上限：后端 totalPages 异常时也不会无限翻页。 */
export const MAX_PAGES = 100;

/** sitemap 同时请求的公开列表页数，低于后端数据库连接池上限。 */
export const SITEMAP_FETCH_CONCURRENCY = 5;

/** 已经抓完第 page 页（0 起）后，是否还需要抓下一页。 */
export function hasNextPage(
  page: number,
  totalPages: number,
  maxPages: number = MAX_PAGES,
): boolean {
  if (totalPages <= 0) {
    return false;
  }
  const nextPage = page + 1;
  return nextPage < totalPages && nextPage < maxPages;
}

/** 一页公开内容列表；PageResponse 结构上满足它，测试可以用普通对象替身。 */
export type SitemapPage<T extends SitemapArticle = SitemapArticle> = {
  items: readonly T[];
  totalPages: number;
};

/**
 * 抓取 sitemap 需要的全部公开内容。
 *
 * 通过注入的 listPage 读取数据，本函数只决定翻页顺序与停止条件，
 * 因此文章和专题共用分页上限，也可以完全不连网络地验证。
 */
export async function collectSitemapArticles<T extends SitemapArticle>(
  listPage: (page: number, size: number) => Promise<SitemapPage<T>>,
  maxPages: number = MAX_PAGES,
  concurrency: number = SITEMAP_FETCH_CONCURRENCY,
): Promise<T[]> {
  const firstPage = await listPage(0, SITEMAP_PAGE_SIZE);
  let pageCount = hasNextPage(0, firstPage.totalPages, maxPages)
    ? Math.min(firstPage.totalPages, maxPages)
    : 1;
  const pages: SitemapPage<T>[] = new Array(pageCount);
  pages[0] = firstPage;
  let nextPage = 1;
  let stopped = false;

  const workerCount = Math.min(Math.max(1, Math.floor(concurrency)), Math.max(0, pageCount - 1));

  async function fetchRemainingPages(): Promise<void> {
    while (!stopped && nextPage < pageCount) {
      const page = nextPage;
      nextPage += 1;
      try {
        const response = await listPage(page, SITEMAP_PAGE_SIZE);
        pages[page] = response;
        if (hasNextPage(page, response.totalPages, maxPages)) {
          pageCount = Math.max(pageCount, Math.min(response.totalPages, maxPages));
        }
      } catch (error) {
        stopped = true;
        throw error;
      }
    }
  }

  const results = await Promise.allSettled(
    Array.from({ length: workerCount }, fetchRemainingPages),
  );
  const failed = results.find((result) => result.status === "rejected");
  if (failed?.status === "rejected") {
    throw failed.reason;
  }

  return pages.flatMap((page) => page.items);
}

/** 在站点基址上拼绝对路径；基址为空时不产生地址。 */
export function joinUrl(baseUrl: string, pathname: string): string {
  const base = withoutTrailingSlashes(baseUrl);
  if (!base) {
    return "";
  }
  return base + "/" + pathname.replace(/^\/+/, "");
}

const XML_ENTITIES: Readonly<Record<string, string>> = {
  "&": "&amp;",
  "<": "&lt;",
  ">": "&gt;",
  '"': "&quot;",
  "'": "&apos;",
};

/** 转义 XML 文本节点的五个特殊字符；URL 里的 & 与引号不转义会让文档非法。 */
export function escapeXml(value: string): string {
  return value.replace(/[&<>"']/g, (character) => XML_ENTITIES[character] ?? character);
}

function urlEntry(loc: string, lastModified?: string): string {
  const escapedLoc = escapeXml(loc);
  if (!lastModified) {
    return "<url><loc>" + escapedLoc + "</loc></url>";
  }
  return (
    "<url><loc>" + escapedLoc + "</loc><lastmod>" + escapeXml(lastModified) + "</lastmod></url>"
  );
}

/**
 * 生成 robots.txt。
 *
 * 允许全部抓取；只有站点配置了公开基址时才追加 Sitemap 行——
 * robots 的 Sitemap 必须是绝对 URL，没有基址就只能省略。
 */
export function buildRobotsTxt(baseUrl: string): string {
  const lines = ["User-agent: *", "Allow: /"];
  const sitemapUrl = joinUrl(baseUrl, "/sitemap.xml");
  if (sitemapUrl) {
    lines.push("", "Sitemap: " + sitemapUrl);
  }
  return lines.join("\n") + "\n";
}

/**
 * 生成 sitemap XML。
 *
 * baseUrl 为空（站点未配置 sitePublicBaseUrl）时返回空 urlset：
 * 没有可用的公开基址就无法拼出正确的绝对地址，宁可不输出条目。
 *
 * 首页条目不带 lastmod：构建时间不是内容新鲜度；文章与专题条目的 lastmod
 * 只取 publishedAt。路径与 canonical、卡片链接共用 articlePath/topicPath。
 */
export function buildSitemap(
  baseUrl: string,
  articles: readonly SitemapArticle[],
  topics: readonly SitemapTopic[] = [],
): string {
  const base = withoutTrailingSlashes(baseUrl);
  const entries: string[] = [];

  if (base) {
    entries.push(urlEntry(base));
    for (const article of articles) {
      entries.push(urlEntry(joinUrl(base, articlePath(article.slug)), article.publishedAt));
    }
    for (const topic of topics) {
      entries.push(urlEntry(joinUrl(base, topicPath(topic.slug)), topic.publishedAt));
    }
  }

  return [
    '<?xml version="1.0" encoding="UTF-8"?>',
    '<urlset xmlns="' + SITEMAP_NAMESPACE + '">',
    ...entries,
    "</urlset>",
  ].join("\n");
}
