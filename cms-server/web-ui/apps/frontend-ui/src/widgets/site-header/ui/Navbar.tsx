import React, { useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import { Search, Menu, X } from 'lucide-react';
import type { NavigationNode, PublicSiteConfig } from '../../../entities/site';
import { SiteSwitcher } from '../../../features/switch-site';
import { ThemeToggle, useThemePreference } from '../../../features/toggle-theme';
import { BrandMark } from '../../../shared/ui';
import { cn } from '../../../lib/cn';

interface NavbarProps {
  siteCode: string;
  config: PublicSiteConfig;
  navigation: NavigationNode[];
  onSearch: (query: string) => void;
}

export const Navbar: React.FC<NavbarProps> = React.memo(({
  siteCode: _siteCode,
  config,
  onSearch,
}) => {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [searchPanelOpen, setSearchPanelOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const { preference } = useThemePreference();

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (searchQuery.trim()) {
      onSearch(searchQuery.trim());
      setSearchPanelOpen(false);
      setMobileMenuOpen(false);
    }
  };

  const closePanels = () => {
    setSearchPanelOpen(false);
    setMobileMenuOpen(false);
  };

  const siteTitle = config.siteName || '知间';
  const tagline = config.tagline || '把值得读的内容，留给愿意慢下来的人。';

  const themeLabelMap: Record<string, string> = {
    light: '浅色模式',
    dark: '深色模式',
    system: '跟随系统',
  };

  return (
    <>
      {/* 顶部实用细条：站点标语与站点切换 */}
      <div className="border-b border-border-subtle bg-surface">
        <div className="w-[min(calc(100%-48px),1200px)] mx-auto h-[36px] flex items-center justify-between gap-4 text-xs text-ink-tertiary">
          <span className="truncate">{tagline}</span>
          <SiteSwitcher />
        </div>
      </div>

      <header className="sticky top-0 z-40 bg-bg-header backdrop-blur-md border-b border-border-subtle transition-colors duration-200">
        <div className="w-[min(calc(100%-48px),1200px)] mx-auto min-h-[72px] flex items-center gap-[36px]">
          {/* 品牌标识 */}
          <Link
            to="/"
            onClick={closePanels}
            className="group inline-flex items-center gap-[10px] text-[21px] font-[750] tracking-[-0.04em] text-ink shrink-0 select-none whitespace-nowrap"
            aria-label={`${siteTitle} 首页`}
          >
            <BrandMark size="md" />
            <span>{siteTitle}</span>
          </Link>

          {/* 桌面端主导航 */}
          <nav className="hidden md:flex items-center gap-[28px] mr-auto" aria-label="主导航">
            {[
              { to: '/', label: '首页' },
              { to: '/columns', label: '栏目' },
              { to: '/category', label: '分类' },
              { to: '/tag', label: '标签' },
              { to: '/archive', label: '归档' },
            ].map(item => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === '/'}
                className={({ isActive }) =>
                  cn(
                    'relative py-[25px] text-[15px] transition-colors select-none whitespace-nowrap',
                    isActive
                      ? 'text-ink font-[650] after:absolute after:bottom-[18px] after:left-0 after:right-0 after:h-[2px] after:bg-accent'
                      : 'text-ink-secondary hover:text-ink hover:font-[650] hover:after:absolute hover:after:bottom-[18px] hover:after:left-0 hover:after:right-0 hover:after:h-[2px] hover:after:bg-accent'
                  )
                }
              >
                {item.label}
              </NavLink>
            ))}
          </nav>

          {/* 头部动作区 */}
          <div className="flex items-center gap-[14px] ml-auto">
            {/* 搜索开关按钮 */}
            <button
              type="button"
              id="searchToggle"
              aria-label={searchPanelOpen ? '关闭搜索' : '打开搜索'}
              aria-expanded={searchPanelOpen}
              aria-controls="searchPanel"
              onClick={() => {
                setSearchPanelOpen(!searchPanelOpen);
                if (mobileMenuOpen) setMobileMenuOpen(false);
              }}
              className={cn(
                'size-[40px] grid place-items-center rounded-full border border-border-subtle bg-surface text-ink-secondary hover:border-border-strong hover:text-ink cursor-pointer transition-colors',
                searchPanelOpen && 'border-accent text-accent'
              )}
            >
              <Search className="size-[19px]" strokeWidth={1.7} aria-hidden="true" />
            </button>

            {/* 深浅主题切换开关 */}
            <ThemeToggle />

            {/* 账号快捷入口 */}
            <div className="hidden md:flex items-center gap-[14px]">
              <Link to="/account" className="text-sm text-ink-secondary hover:text-accent font-medium transition-colors">
                我的
              </Link>
              <Link to="/login" className="text-sm text-ink-secondary hover:text-accent font-medium transition-colors">
                登录
              </Link>
              <Link
                to="/register"
                className="inline-flex items-center justify-center min-h-[38px] px-[14px] rounded-[11px] text-[13px] font-[650] bg-accent text-on-accent shadow-accent hover:bg-accent-hover transition-colors"
              >
                免费注册
              </Link>
            </div>

            {/* 移动端汉堡菜单开关 */}
            <button
              type="button"
              id="menuToggle"
              aria-label={mobileMenuOpen ? '关闭菜单' : '打开菜单'}
              aria-expanded={mobileMenuOpen}
              aria-controls="mobileNav"
              onClick={() => {
                setMobileMenuOpen(!mobileMenuOpen);
                if (searchPanelOpen) setSearchPanelOpen(false);
              }}
              className="md:hidden size-[40px] grid place-items-center rounded-full border border-border-subtle bg-surface text-ink-secondary hover:border-border-strong hover:text-ink cursor-pointer transition-colors"
            >
              {mobileMenuOpen ? (
                <X className="size-[20px]" strokeWidth={1.7} aria-hidden="true" />
              ) : (
                <Menu className="size-[20px]" strokeWidth={1.7} aria-hidden="true" />
              )}
            </button>
          </div>
        </div>

        {/* 折叠搜索面板 */}
        {searchPanelOpen && (
          <div id="searchPanel" className="border-t border-border-subtle bg-surface py-[16px] animate-in fade-in slide-in-from-top-1 duration-150">
            <form
              onSubmit={handleSearchSubmit}
              role="search"
              className="w-[min(calc(100%-48px),1200px)] mx-auto flex items-center gap-[12px]"
            >
              <label htmlFor="searchInput" className="sr-only">
                搜索文章、栏目或关键词
              </label>
              <input
                id="searchInput"
                type="search"
                autoFocus
                placeholder="搜索文章、栏目或关键词..."
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                className="flex-1 min-w-0 h-[48px] px-[16px] rounded-[10px] border border-border-input bg-input text-ink text-sm outline-none transition-colors placeholder:text-ink-placeholder"
              />
              <button
                type="submit"
                className="min-h-[48px] px-[20px] rounded-[10px] bg-accent text-on-accent text-sm font-semibold shadow-accent hover:bg-accent-hover cursor-pointer transition-colors"
              >
                搜索
              </button>
            </form>
          </div>
        )}

        {/* 移动端全景导航抽屉 */}
        {mobileMenuOpen && (
          <nav
            id="mobileNav"
            aria-label="移动端导航"
            className="lg:hidden border-t border-border-subtle bg-surface px-[24px] py-[16px] grid gap-[4px] max-h-[calc(100vh-80px)] overflow-y-auto animate-in fade-in slide-in-from-top-2 duration-200"
          >
            {[
              { to: '/', label: '首页' },
              { to: '/columns', label: '栏目浏览' },
              { to: '/category', label: '主题分类' },
              { to: '/tag', label: '标签聚合' },
              { to: '/archive', label: '文章归档' },
              { to: '/subscribe', label: '邮件订阅' },
              { to: '/sitemap', label: '站点地图' },
              { to: '/about', label: '关于知间' },
              { to: '/contact', label: '联系我们' },
              { to: '/account', label: '个人中心' },
              { to: '/login', label: '登录' },
              { to: '/register', label: '免费注册' },
            ].map(item => (
              <Link
                key={item.to}
                to={item.to}
                onClick={closePanels}
                className="px-[12px] py-[12px] rounded-[10px] text-[15px] font-medium text-ink hover:bg-surface-hover hover:text-accent transition-colors"
              >
                {item.label}
              </Link>
            ))}
            <p className="mt-[10px] pt-[12px] border-t border-border-subtle text-xs text-ink-tertiary px-[12px]">
              当前显示：<span>{themeLabelMap[preference] || '跟随系统'}</span> · 可通过顶部按钮切换深浅色
            </p>
          </nav>
        )}
      </header>
    </>
  );
});

