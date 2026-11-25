import { getSiteConfig } from "../../../lib/api";
import { buildRobotsTxt } from "../../../lib/sitemap";
import { siteCodes, siteMap } from "../../../lib/site";

/** 与 sitemap 同窗口重建：robots 只随公开基址变化。 */
export const revalidate = 600;

const TEXT_CONTENT_TYPE = "text/plain; charset=utf-8";

type RobotsRouteContext = {
  params: Promise<{ siteCode: string }>;
};

export async function GET(_request: Request, { params }: RobotsRouteContext): Promise<Response> {
  const { siteCode } = await params;

  if (!siteCodes(siteMap).includes(siteCode)) {
    return new Response("Not Found", {
      status: 404,
      headers: { "content-type": TEXT_CONTENT_TYPE },
    });
  }

  const config = await getSiteConfig(siteCode);
  const baseUrl =
    config.configured.sitePublicBaseUrl === true ? (config.values.sitePublicBaseUrl ?? "") : "";

  return new Response(buildRobotsTxt(baseUrl), {
    headers: { "content-type": TEXT_CONTENT_TYPE },
  });
}
