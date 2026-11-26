import type { Metadata } from "next";

import { HomeCarousel } from "@/components/home/HomeCarousel";
import { HomeFeed } from "@/components/home/HomeFeed";
import { HomeHero } from "@/components/home/HomeHero";
import { HomeSidebar } from "@/components/home/HomeSidebar";
import { TopicStrip } from "@/components/home/TopicStrip";
import { StatePanel } from "@/components/ui/StatePanel";
import { getHomepage, getNavigation, getSiteConfig } from "@/lib/api";
import { buildHomepageView } from "@/lib/homepage";
import { rethrowAsNotFound } from "@/lib/notFound";
import { homeMetadata, siteBaseUrl } from "@/lib/seo";
import { requireSiteCodes, siteMap } from "@/lib/site";
import type {
  NavigationNode,
  PublicHomepageResponse,
  PublicSiteConfigResponse,
} from "@/lib/types";

export const dynamicParams = false;
export const revalidate = 300;

// oxlint-disable-next-line react/only-export-components -- Next.js 要求页面同时导出 generateStaticParams。
export function generateStaticParams() {
  return requireSiteCodes(siteMap).map((siteCode) => ({ siteCode }));
}

type SitePageProps = {
  params: Promise<{ siteCode: string }>;
};

// oxlint-disable-next-line react/only-export-components -- Next.js 要求页面同时导出 generateMetadata。
export async function generateMetadata({ params }: SitePageProps): Promise<Metadata> {
  const { siteCode } = await params;
  try {
    const config = await getSiteConfig(siteCode);
    return homeMetadata(config, siteBaseUrl(config));
  } catch (error) {
    return rethrowAsNotFound(error);
  }
}

export default async function SiteHomePage({ params }: SitePageProps) {
  const { siteCode } = await params;

  let config: PublicSiteConfigResponse;
  let homepage: PublicHomepageResponse;
  let navigation: NavigationNode[];
  try {
    [config, homepage, navigation] = await Promise.all([
      getSiteConfig(siteCode),
      getHomepage(siteCode),
      getNavigation(siteCode),
    ]);
  } catch (error) {
    rethrowAsNotFound(error);
  }

  const view = buildHomepageView(homepage.modules ?? [], navigation);
  const siteName = config.values.siteName?.trim() || null;
  const tagline = config.values.tagline?.trim() || null;

  if (!view.featuredArticle) {
    return (
      <div className="shell page-shell">
        <StatePanel title="暂无内容" description="该站点尚未发布可展示的首页内容。" />
      </div>
    );
  }

  return (
    <div className="shell page-shell">
      <HomeHero
        siteName={siteName}
        tagline={tagline}
        featuredArticle={view.featuredArticle}
        articleCount={view.articleCount}
        topicCount={view.topics.length}
      />
      <HomeCarousel slides={view.slides} />
      <TopicStrip topics={view.topics} />
      <section className="border-t border-border-subtle py-[var(--spacing-56)]">
        <div className="grid grid-cols-1 items-start gap-[calc(var(--spacing)*36)] lg:grid-cols-[minmax(0,1fr)_var(--layout-content-rail)] lg:gap-[var(--spacing-56)]">
          <HomeFeed articles={view.feedArticles} />
          <HomeSidebar articles={view.feedArticles} siteName={siteName} />
        </div>
      </section>
    </div>
  );
}
