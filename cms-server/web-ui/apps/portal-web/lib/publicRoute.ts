/**
 * sitemap.xml / robots.txt 两个 Route Handler 共用的站点校验与配置读取。
 *
 * Route Handler 不适用页面的 dynamicParams，未知站点必须自己拒绝；
 * 站点在映射里但公开配置返回 404（已停用或已删除）时同样返回 404，而不是 500。
 */

import { getSiteConfig, isNotFound } from "@/lib/api";
import { siteBaseUrl } from "@/lib/seo";
import { siteCodes, siteMap } from "@/lib/site";
import type { PublicSiteConfigResponse } from "@/lib/types";

const knownSiteCodes: ReadonlySet<string> = new Set(siteCodes(siteMap));

/** 站点是否在静态 Host 映射里。 */
export function isKnownSite(siteCode: string): boolean {
  return knownSiteCodes.has(siteCode);
}

/** 中性 404：不透露站点是否存在。 */
export function notFoundResponse(): Response {
  return new Response("Not Found", {
    status: 404,
    headers: { "content-type": "text/plain; charset=utf-8" },
  });
}

/** 读取站点公开配置；公开 API 返回 404 时返回 null，其他失败继续抛。 */
export async function loadPublicConfig(siteCode: string): Promise<PublicSiteConfigResponse | null> {
  try {
    return await getSiteConfig(siteCode);
  } catch (error) {
    if (isNotFound(error)) {
      return null;
    }
    throw error;
  }
}

/** 可用的公开基址；未配置时为空串，调用方据此省略绝对地址。 */
export function configuredBaseUrl(
  config: Pick<PublicSiteConfigResponse, "values" | "configured">,
): string {
  return siteBaseUrl(config) ?? "";
}
