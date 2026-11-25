import { getSiteConfig, listArticles } from "../../../lib/api";
import { buildSitemap, collectSitemapArticles } from "../../../lib/sitemap";
import { siteCodes, siteMap } from "../../../lib/site";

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
  if (!siteCodes(siteMap).includes(siteCode)) {
    return new Response("Not Found", {
      status: 404,
      headers: { "content-type": "text/plain; charset=utf-8" },
    });
  }

  const config = await getSiteConfig(siteCode);
  const baseUrl =
    config.configured.sitePublicBaseUrl === true ? (config.values.sitePublicBaseUrl ?? "") : "";

  // 没有公开基址就拼不出绝对地址：输出空 urlset，而不是猜一个站点域名。
  if (!baseUrl.trim()) {
    return new Response(buildSitemap("", []), {
      headers: { "content-type": XML_CONTENT_TYPE },
    });
  }

  const articles = await collectSitemapArticles((page, size) =>
    listArticles(siteCode, { page, size }),
  );

  return new Response(buildSitemap(baseUrl, articles, new Date()), {
    headers: { "content-type": XML_CONTENT_TYPE },
  });
}
