import {
  configuredBaseUrl,
  isKnownSite,
  loadPublicConfig,
  notFoundResponse,
} from "../../../lib/publicRoute";
import { buildRobotsTxt } from "../../../lib/sitemap";

/** 与 sitemap 同窗口重建：robots 只随公开基址变化。 */
export const revalidate = 600;

const TEXT_CONTENT_TYPE = "text/plain; charset=utf-8";

type RobotsRouteContext = {
  params: Promise<{ siteCode: string }>;
};

export async function GET(_request: Request, { params }: RobotsRouteContext): Promise<Response> {
  const { siteCode } = await params;

  if (!isKnownSite(siteCode)) {
    return notFoundResponse();
  }

  const config = await loadPublicConfig(siteCode);
  if (!config) {
    return notFoundResponse();
  }

  return new Response(buildRobotsTxt(configuredBaseUrl(config)), {
    headers: { "content-type": TEXT_CONTENT_TYPE },
  });
}
