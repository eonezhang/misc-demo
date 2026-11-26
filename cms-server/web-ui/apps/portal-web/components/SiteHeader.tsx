"use client";

import { useState, useSyncExternalStore, type FormEvent } from "react";
import { ChevronDown, Menu, Search, X } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";

import { ThemeToggle } from "@/components/ThemeToggle";
import { BrandMark } from "@/components/ui/BrandMark";
import { cn } from "@/lib/cn";

type SiteHeaderProps = {
  siteCode: string;
  siteName: string;
};

const NAV_ITEMS = [
  { href: "/", label: "首页" },
  { href: "/columns", label: "栏目" },
  { href: "/category", label: "分类" },
  { href: "/tag", label: "标签" },
  { href: "/archive", label: "归档" },
] as const;

const MOBILE_NAV_ITEMS = [
  { href: "/", label: "首页" },
  { href: "/columns", label: "栏目浏览" },
  { href: "/category", label: "主题分类" },
  { href: "/tag", label: "标签聚合" },
  { href: "/archive", label: "文章归档" },
  { href: "/subscribe", label: "邮件订阅" },
  { href: "/sitemap", label: "站点地图" },
  { href: "/about", label: "关于知间" },
  { href: "/contact", label: "联系我们" },
  { href: "/account", label: "个人中心" },
  { href: "/login", label: "登录" },
  { href: "/register", label: "免费注册" },
] as const;

function subscribeThemeLabel(onChange: () => void): () => void {
  const observer = new MutationObserver(onChange);
  observer.observe(document.documentElement, {
    attributes: true,
    attributeFilter: ["data-theme-resolved"],
  });
  return () => observer.disconnect();
}

function getThemeLabel(): string {
  return document.documentElement.dataset.themeResolved === "dark" ? "深色模式" : "浅色模式";
}

function publicPathname(pathname: string, siteCode: string): string {
  const sitePrefix = `/${siteCode}`;
  if (pathname === sitePrefix || pathname === `${sitePrefix}/`) return "/";
  return pathname.startsWith(`${sitePrefix}/`) ? pathname.slice(sitePrefix.length) : pathname;
}

function isActivePath(pathname: string, href: string): boolean {
  return href === "/" ? pathname === "/" : pathname === href || pathname.startsWith(`${href}/`);
}

function handleSearch(query: string): void {
  void query;
  // TODO: 接入 Portal 的文章搜索路由与查询参数。
}

function handleSiteSwitch(): void {
  // TODO: 接入跨 Host 的站点切换入口与可选站点列表。
}

export function SiteHeader({ siteCode, siteName }: SiteHeaderProps) {
  const pathname = usePathname();
  const activePathname = publicPathname(pathname, siteCode);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [searchPanelOpen, setSearchPanelOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState("");
  const themeLabel = useSyncExternalStore(subscribeThemeLabel, getThemeLabel, () => "跟随系统");

  const closePanels = () => {
    setSearchPanelOpen(false);
    setMobileMenuOpen(false);
  };

  const handleSearchToggle = () => {
    setSearchPanelOpen((open) => !open);
    setMobileMenuOpen(false);
  };

  const handleMobileMenuToggle = () => {
    setMobileMenuOpen((open) => !open);
    setSearchPanelOpen(false);
  };

  const handleSearchSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const query = searchQuery.trim();
    if (!query) return;
    handleSearch(query);
    closePanels();
  };

  return (
    <header className="sticky top-0 z-[var(--z-header)] border-b border-border-subtle bg-bg-header backdrop-blur-md transition-colors duration-base">
      <div className="shell flex min-h-[var(--layout-header-height-sm)] items-center gap-[var(--spacing-36)] sm:min-h-[var(--layout-header-height)]">
        <Link
          href="/"
          onClick={closePanels}
          className="group inline-flex shrink-0 items-center gap-[var(--spacing-10)] font-display text-[calc(var(--spacing)*21)] tracking-tight text-ink whitespace-nowrap select-none"
          aria-label={`${siteName} 首页`}
        >
          <BrandMark size="md" />
          <span>{siteName}</span>
        </Link>

        <nav className="mr-auto hidden items-center gap-[var(--spacing-28)] md:flex" aria-label="主导航">
          {NAV_ITEMS.map((item) => {
            const isActive = isActivePath(activePathname, item.href);
            return (
              <Link
                key={item.href}
                href={item.href}
                aria-current={isActive ? "page" : undefined}
                onClick={closePanels}
                className={cn(
                  "relative py-[calc(var(--spacing)*25)] text-[calc(var(--spacing)*15)] whitespace-nowrap transition-colors select-none",
                  isActive
                    ? "font-semibold text-ink after:absolute after:right-0 after:bottom-[var(--spacing-18)] after:left-0 after:h-[calc(var(--spacing)*2)] after:bg-accent"
                    : "text-ink-secondary hover:font-semibold hover:text-ink hover:after:absolute hover:after:right-0 hover:after:bottom-[var(--spacing-18)] hover:after:left-0 hover:after:h-[calc(var(--spacing)*2)] hover:after:bg-accent",
                )}
              >
                {item.label}
              </Link>
            );
          })}
        </nav>

        <div className="ml-auto flex items-center gap-[var(--spacing-14)]">
          <button
            type="button"
            id="searchToggle"
            aria-label={searchPanelOpen ? "关闭搜索" : "打开搜索"}
            aria-expanded={searchPanelOpen}
            aria-controls="searchPanel"
            onClick={handleSearchToggle}
            className={cn(
              "grid size-[var(--button-size-icon)] cursor-pointer place-items-center rounded-full border border-border-subtle bg-surface text-ink-secondary transition-colors hover:border-border-strong hover:text-ink",
              searchPanelOpen && "border-accent text-accent",
            )}
          >
            <Search className="size-[calc(var(--spacing)*19)]" strokeWidth={1.7} aria-hidden="true" />
          </button>

          <ThemeToggle />

          <div className="hidden items-center gap-[var(--spacing-14)] md:flex">
            <Link href="/account" className="text-sm font-medium text-ink-secondary transition-colors hover:text-accent">
              我的
            </Link>
            <Link href="/login" className="text-sm font-medium text-ink-secondary transition-colors hover:text-accent">
              登录
            </Link>
            <Link
              href="/register"
              className="inline-flex min-h-[calc(var(--spacing)*38)] items-center justify-center rounded-[calc(var(--spacing)*11)] bg-accent px-[calc(var(--spacing)*14)] text-[calc(var(--spacing)*13)] font-[650] text-on-accent shadow-accent transition-colors hover:bg-accent-hover"
            >
              免费注册
            </Link>
          </div>

          <button
            type="button"
            id="menuToggle"
            aria-label={mobileMenuOpen ? "关闭菜单" : "打开菜单"}
            aria-expanded={mobileMenuOpen}
            aria-controls="mobileNav"
            onClick={handleMobileMenuToggle}
            className="grid size-[var(--button-size-icon)] cursor-pointer place-items-center rounded-full border border-border-subtle bg-surface text-ink-secondary transition-colors hover:border-border-strong hover:text-ink md:hidden"
          >
            {mobileMenuOpen ? (
              <X className="size-[var(--icon-size-md)]" strokeWidth={1.7} aria-hidden="true" />
            ) : (
              <Menu className="size-[var(--icon-size-md)]" strokeWidth={1.7} aria-hidden="true" />
            )}
          </button>
        </div>
      </div>

      {searchPanelOpen ? (
        <div id="searchPanel" className="border-t border-border-subtle bg-surface py-[var(--spacing-16)]">
          <form role="search" onSubmit={handleSearchSubmit} className="shell flex items-center gap-[var(--spacing-12)]">
            <label htmlFor="searchInput" className="sr-only">搜索文章、栏目或关键词</label>
            <input
              id="searchInput"
              type="search"
              autoFocus
              placeholder="搜索文章、栏目或关键词"
              value={searchQuery}
              onChange={(event) => setSearchQuery(event.target.value)}
              className="h-[var(--input-height-lg)] min-w-0 flex-1 rounded-md border border-border-input bg-input px-[var(--spacing-16)] text-sm text-ink placeholder:text-ink-placeholder"
            />
            <button
              type="submit"
              className="min-h-[var(--button-height-lg)] cursor-pointer rounded-[var(--button-radius)] bg-accent px-[var(--button-padding-x-lg)] text-sm font-semibold text-on-accent shadow-accent transition-colors hover:bg-accent-hover"
            >
              搜索
            </button>
          </form>
        </div>
      ) : null}

      {mobileMenuOpen ? (
        <nav
          id="mobileNav"
          aria-label="移动端导航"
          className="grid max-h-[calc(100vh-var(--layout-header-height))] gap-[var(--spacing-4)] overflow-y-auto border-t border-border-subtle bg-surface px-[var(--spacing-24)] py-[var(--spacing-16)] md:hidden"
        >
          <div className="mb-[var(--spacing-8)] flex justify-start">
            <button
              type="button"
              onClick={handleSiteSwitch}
              aria-haspopup="true"
              className="inline-flex min-h-[var(--button-height-sm)] cursor-pointer items-center gap-[var(--spacing-8)] rounded-[var(--button-radius)] px-[var(--button-padding-x-sm)] text-sm text-ink-secondary transition-colors hover:bg-raised hover:text-ink"
            >
              <span className="hidden text-ink-tertiary sm:inline">站点</span>
              <span className="text-ink">{siteName}</span>
              <span className="hidden font-mono text-xs text-ink-tertiary xl:inline">{siteCode}</span>
              <ChevronDown className="size-[var(--icon-size-xs)] text-ink-tertiary" strokeWidth={1.5} aria-hidden="true" />
            </button>
          </div>
          {MOBILE_NAV_ITEMS.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              onClick={closePanels}
              className="rounded-[calc(var(--spacing)*10)] px-[var(--spacing-12)] py-[var(--spacing-12)] text-[calc(var(--spacing)*15)] font-medium text-ink transition-colors hover:bg-surface-hover hover:text-accent"
            >
              {item.label}
            </Link>
          ))}
          <p className="mt-[var(--spacing-10)] border-t border-border-subtle px-[var(--spacing-12)] pt-[var(--spacing-12)] text-xs text-ink-tertiary">
            当前显示：<span>{themeLabel}</span> · 可通过顶部按钮切换深浅色
          </p>
        </nav>
      ) : null}
    </header>
  );
}
