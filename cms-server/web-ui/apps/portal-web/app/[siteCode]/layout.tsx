import type { Metadata } from "next";
import type { ReactNode } from "react";
import { notFound } from "next/navigation";

import { SiteLayout } from "../../components/SiteLayout";
import { getNavigation, getSiteConfig, isNotFound } from "../../lib/api";
import { siteMetadata } from "../../lib/seo";
import { siteCodes, siteMap } from "../../lib/site";
import type { NavigationNode, PublicSiteConfigResponse } from "../../lib/types";

const knownSiteCodes = new Set(siteCodes(siteMap));

function requireKnownSite(siteCode: string): void {
  if (!knownSiteCodes.has(siteCode)) {
    notFound();
  }
}

async function loadConfig(siteCode: string): Promise<PublicSiteConfigResponse> {
  requireKnownSite(siteCode);
  try {
    return await getSiteConfig(siteCode);
  } catch (error) {
    if (isNotFound(error)) {
      notFound();
    }
    throw error;
  }
}

async function loadNavigation(siteCode: string): Promise<NavigationNode[]> {
  requireKnownSite(siteCode);
  try {
    return await getNavigation(siteCode);
  } catch (error) {
    if (isNotFound(error)) {
      notFound();
    }
    throw error;
  }
}

type SiteCodeParams = {
  params: Promise<{ siteCode: string }>;
};

// oxlint-disable-next-line react/only-export-components -- Next.js 要求 layout 同时导出 generateMetadata。
export async function generateMetadata({ params }: SiteCodeParams): Promise<Metadata> {
  const { siteCode } = await params;
  return siteMetadata(await loadConfig(siteCode));
}

type SiteLayoutRouteProps = SiteCodeParams & {
  children: ReactNode;
};

/**
 * 站点级布局：先校验 siteCode 属于静态站点映射，再并行读取公开配置与导航。
 * 公开 API 的 404 映射为 notFound()，其他失败继续抛出让 Next 呈现错误。
 */
export default async function SiteLayoutRoute({ params, children }: SiteLayoutRouteProps) {
  const { siteCode } = await params;
  const [config, navigation] = await Promise.all([loadConfig(siteCode), loadNavigation(siteCode)]);

  return (
    <SiteLayout config={config} navigation={navigation}>
      {children}
    </SiteLayout>
  );
}
