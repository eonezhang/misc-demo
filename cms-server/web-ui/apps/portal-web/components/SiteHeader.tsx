import Link from "next/link";

import { moduleHref } from "../lib/homepage";
import type { NavigationNode, PublicSiteConfigResponse } from "../lib/types";
import { cn } from "../lib/cn";
import { BrandMark } from "./ui/BrandMark";

type SiteHeaderProps = {
  config: PublicSiteConfigResponse;
  navigation: NavigationNode[];
};

function navLinkClass(depth: number): string {
  return depth === 0
    ? "text-[calc(var(--spacing)*15)] font-medium text-ink-secondary transition-colors whitespace-nowrap hover:text-ink"
    : "text-[calc(var(--spacing)*13)] text-ink-tertiary transition-colors whitespace-nowrap hover:text-accent";
}

/**
 * 导航树递归渲染：本应用只有首页模块锚点，所有层级都链接到 /#module-{code}，
 * 不生成会 404 的栏目/列表地址。
 */
function NavigationItems({ nodes, depth }: { nodes: NavigationNode[]; depth: number }) {
  return (
    <ul
      className={cn(
        "flex flex-wrap items-center",
        depth === 0
          ? "gap-x-[calc(var(--spacing)*24)] gap-y-[calc(var(--spacing)*6)]"
          : "gap-x-[calc(var(--spacing)*10)] gap-y-[calc(var(--spacing)*4)]",
      )}
    >
      {nodes.map((node) => (
        <li
          key={node.code}
          className="flex flex-wrap items-center gap-x-[calc(var(--spacing)*8)] gap-y-[calc(var(--spacing)*4)]"
        >
          <Link href={moduleHref(node.code)} className={navLinkClass(depth)}>
            {node.name}
          </Link>
          {node.children.length > 0 ? (
            <NavigationItems nodes={node.children} depth={depth + 1} />
          ) : null}
        </li>
      ))}
    </ul>
  );
}

/** 页头只消费公开配置与导航 API；不含站点切换器、主题切换器与搜索入口。 */
export function SiteHeader({ config, navigation }: SiteHeaderProps) {
  const siteName = config.values.siteName?.trim() || null;

  return (
    <header className="sticky top-0 z-[var(--z-header)] border-b border-border-subtle bg-bg-header backdrop-blur-md">
      <div className="shell flex min-h-[var(--layout-header-height-sm)] items-center gap-[calc(var(--spacing)*24)] sm:min-h-[var(--layout-header-height)]">
        <Link
          href="/"
          className="group inline-flex shrink-0 items-center gap-[calc(var(--spacing)*10)] font-display text-[calc(var(--spacing)*21)] tracking-tight text-ink transition-colors select-none"
          aria-label={siteName ? siteName + " 首页" : "首页"}
        >
          <BrandMark size="md" />
          {siteName ? <span className="whitespace-nowrap">{siteName}</span> : null}
        </Link>
        {navigation.length > 0 ? (
          <nav aria-label="主导航" className="min-w-0">
            <NavigationItems nodes={navigation} depth={0} />
          </nav>
        ) : null}
      </div>
    </header>
  );
}
