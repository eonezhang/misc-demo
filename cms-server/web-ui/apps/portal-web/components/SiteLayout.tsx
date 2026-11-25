import type { ReactNode } from "react";

import type { NavigationNode, PublicSiteConfigResponse } from "../lib/types";
import { SiteFooter } from "./SiteFooter";
import { SiteHeader } from "./SiteHeader";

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
        className="sr-only focus-visible:not-sr-only focus-visible:fixed focus-visible:top-[calc(var(--spacing)*12)] focus-visible:left-[var(--spacing-16)] focus-visible:z-[var(--z-skip)] focus-visible:rounded-sm focus-visible:bg-ink focus-visible:px-[calc(var(--spacing)*16)] focus-visible:py-[calc(var(--spacing)*10)] focus-visible:text-ink-inverse focus-visible:shadow-e2"
      >
        跳到主要内容
      </a>
      <SiteHeader config={config} navigation={navigation} />
      <main id="main" className="w-full flex-1">
        {children}
      </main>
      <SiteFooter config={config} />
    </div>
  );
}
