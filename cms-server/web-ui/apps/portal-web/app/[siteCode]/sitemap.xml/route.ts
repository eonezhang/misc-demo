import { listArticles, listTopics } from "@/lib/api";
import {
  configuredBaseUrl,
  isKnownSite,
  loadPublicConfig,
  notFoundResponse,
} from "@/lib/publicRoute";
import { buildSitemap, collectSitemapArticles } from "@/lib/sitemap";

/** sitemap 每 600 秒重建；站点停用后的可见窗口由此限制（见 ADR-0016）。 */
export const revalidate = 600;

const XML_CONTENT_TYPE = "application/xml; charset=utf-8";

/** route handler 的 params 在 Next 16 是异步的。 */
type SitemapRouteContext = {
  params: Promise<{ siteCode: string }>;
};

export async function GET(_request: Request, { params }: SitemapRouteContext): Promise<Response> {
  const { siteCode } = await params;

  // Route Handler 不适用页面的 dynamicParams，未知站点必须在这里拒绝。
  if (!isKnownSite(siteCode)) {
    return notFoundResponse();
  }

  // 站点已停用或已删除：公开配置返回 404，映射里仍留着它。
  const config = await loadPublicConfig(siteCode);
  if (!config) {
    return notFoundResponse();
  }

  // 没有公开基址就拼不出绝对地址：输出空 urlset，而不是猜一个站点域名。
  const baseUrl = configuredBaseUrl(config);
  if (!baseUrl) {
    return new Response(buildSitemap("", []), {
      headers: { "content-type": XML_CONTENT_TYPE },
    });
  }

  const [articles, topics] = await Promise.all([
    collectSitemapArticles((page, size) => listArticles(siteCode, { page, size })),
    collectSitemapArticles((page, size) => listTopics(siteCode, { page, size })),
  ]);

  return new Response(buildSitemap(baseUrl, articles, topics), {
    headers: { "content-type": XML_CONTENT_TYPE },
  });
}
