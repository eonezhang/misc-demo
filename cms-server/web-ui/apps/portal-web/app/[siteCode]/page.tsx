import type { Metadata } from "next";

import { ArticleCard } from "../../components/ArticleCard";
import { StatePanel } from "../../components/ui/StatePanel";
import { getHomepage, getNavigation, getSiteConfig } from "../../lib/api";
import { moduleAnchorId, moduleTitle, toCardArticle } from "../../lib/homepage";
import { rethrowAsNotFound } from "../../lib/notFound";
import { homeMetadata, siteBaseUrl } from "../../lib/seo";
import { siteCodes, siteMap } from "../../lib/site";
import type {
  HomepageModule,
  NavigationNode,
  PublicHomepageResponse,
  PublicSiteConfigResponse,
} from "../../lib/types";

export const dynamicParams = false;
export const revalidate = 300;

// oxlint-disable-next-line react/only-export-components -- Next.js 要求页面同时导出 generateStaticParams。
export function generateStaticParams() {
  return siteCodes(siteMap).map((siteCode) => ({ siteCode }));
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

  // 公开 API 不会返回空模块，这里仍按空数组防护，避免版式出现空标题块。
  const modules: HomepageModule[] = (homepage.modules ?? []).filter(
    (module) => module.items.length > 0,
  );
  const siteName = config.values.siteName?.trim() || null;
  const tagline = config.values.tagline?.trim() || null;

  return (
    <div className="shell page-shell">
      {siteName || tagline ? (
        <header className="mb-[var(--spacing-32)]">
          {siteName ? (
            <h1 className="font-display text-fluid-hero-mobile text-ink sm:text-fluid-hero">
              {siteName}
            </h1>
          ) : null}
          {tagline ? (
            <p className="mt-[var(--spacing-12)] max-w-[calc(var(--spacing)*560)] text-ink-secondary">
              {tagline}
            </p>
          ) : null}
        </header>
      ) : null}

      {modules.length === 0 ? (
        <StatePanel title="暂无内容" description="该站点尚未发布可展示的首页内容。" />
      ) : (
        modules.map((module, index) => {
          const anchorId = moduleAnchorId(module, index);
          return (
            <section
              key={anchorId + "-" + index}
              id={anchorId}
              className="scroll-mt-[var(--spacing-96)] border-b border-border-subtle py-[var(--spacing-40)] first:pt-0 last:border-b-0"
            >
              <h2 className="mb-[var(--spacing-24)] font-display text-card-title text-ink">
                {moduleTitle(module, navigation)}
              </h2>
              <div className="grid grid-cols-1 gap-x-[var(--spacing-28)] gap-y-[var(--spacing-36)] sm:grid-cols-2 lg:grid-cols-3">
                {module.items.map((item) => (
                  <ArticleCard key={item.slug} article={toCardArticle(item)} />
                ))}
              </div>
            </section>
          );
        })
      )}
    </div>
  );
}
