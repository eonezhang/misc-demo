import type { ReactNode } from "react";

import type { NavigationNode, PublicSiteConfigResponse } from "@/lib/types";
import { SiteFooter } from "@/components/SiteFooter";
import { SiteHeader } from "@/components/SiteHeader";

type SiteLayoutProps = {
  config: PublicSiteConfigResponse;
  navigation: NavigationNode[];
  children: ReactNode;
};

/** 站点外壳：跳转链接 + 页头 + 主内容 + 页脚；数据全部来自公开 API。 */
export function SiteLayout({ config, navigation, children }: SiteLayoutProps) {
  return (
    <div className="flex min-h-screen flex-col bg-page text-ink">
      <a
        href="#main"
        className="sr-only focus-visible:not-sr-only focus-visible:fixed focus-visible:top-[var(--spacing-12)] focus-visible:left-[var(--spacing-16)] focus-visible:z-[var(--z-skip)] focus-visible:rounded-sm focus-visible:bg-ink focus-visible:px-[var(--spacing-16)] focus-visible:py-[var(--spacing-10)] focus-visible:text-ink-inverse focus-visible:shadow-e2"
      >
        跳到主要内容
      </a>
      <SiteHeader
        siteCode={config.siteCode}
        siteName={config.values.siteName?.trim() || "知间"}
      />
      <main id="main" className="w-full flex-1">
        {children}
      </main>
      <SiteFooter config={config} navigation={navigation} />
    </div>
  );
}
