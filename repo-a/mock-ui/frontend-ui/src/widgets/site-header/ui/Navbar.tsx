import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Search, Menu, X, ChevronDown } from 'lucide-react';
import type { NavigationNode, PublicSiteConfig } from '../../../entities/site';
import { SiteSwitcher } from '../../../features/switch-site';
import { ThemeToggle } from '../../../features/toggle-theme';

interface NavbarProps {
  siteCode: string;
  config: PublicSiteConfig;
  navigation: NavigationNode[];
  onSearch: (query: string) => void;
}

const columnHref = (code: string) => `/articles?column=${encodeURIComponent(code)}`;

const navLinkClass = 'inline-flex items-center gap-1 h-9 text-sm text-fg-2 hover:text-fg transition-colors duration-150';
const menuItemClass = 'flex items-center h-9 px-3 rounded-md text-sm text-fg-2 hover:text-fg hover:bg-raised transition-colors duration-150';

export const Navbar: React.FC<NavbarProps> = React.memo(({
  siteCode,
  config,
  navigation,
  onSearch,
}) => {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    if (searchQuery.trim()) {
      onSearch(searchQuery.trim());
      setMobileMenuOpen(false);
    }
  };

  const closeMenu = () => setMobileMenuOpen(false);
  const siteTitle = config.siteName || siteCode;
  const tagline = config.tagline;

  return (
    <>
      {/* 顶部细条：站点标语与站点切换 */}
      <div className="border-b border-line bg-surface">
        <div className="max-w-[1440px] mx-auto px-4 sm:px-6 lg:px-8 h-10 flex items-center justify-between gap-4 text-meta text-fg-3">
          <span className="truncate">{tagline}</span>
          <SiteSwitcher />
        </div>
      </div>

      <header className="sticky top-0 z-40 bg-canvas border-b border-line">
        <div className="max-w-[1440px] mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-8">
          <Link to="/" className="flex items-center gap-3 shrink-0">
            {config.logoMediaUrl ? (
              <img src={config.logoMediaUrl} alt="" className="h-8 w-auto" />
            ) : null}
            <span className="font-serif text-xl font-semibold text-fg">{siteTitle}</span>
          </Link>

          <nav className="hidden lg:flex items-center gap-6 flex-1" aria-label="栏目导航">
            <Link to="/" className={navLinkClass}>首页</Link>
            <Link to="/articles" className={navLinkClass}>全部文章</Link>

            {navigation.map(node => {
              const hasChildren = node.children && node.children.length > 0;
              return (
                <div key={node.code} className="relative group">
                  <Link to={columnHref(node.code)} className={navLinkClass}>
                    <span>{node.name}</span>
                    {hasChildren && <ChevronDown className="size-4 text-fg-3" strokeWidth={1.5} />}
                  </Link>

                  {hasChildren && (
                    <div className="absolute top-full left-0 pt-2 w-48 z-50 hidden group-hover:block group-focus-within:block">
                      <div className="rounded-xl bg-surface border border-line shadow-lg shadow-black/5 p-1">
                        <Link to={columnHref(node.code)} className={menuItemClass}>
                          全部{node.name}
                        </Link>
                        <div className="h-px bg-line my-1" />
                        {node.children.map(child => (
                          <Link key={child.code} to={columnHref(child.code)} className={menuItemClass}>
                            {child.name}
                          </Link>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              );
            })}
          </nav>

          <div className="flex items-center gap-2">
            <form
              onSubmit={handleSearch}
              role="search"
              className="hidden sm:flex items-center gap-2 h-9 px-3 rounded-lg bg-raised border border-line focus-within:border-line-strong transition-colors duration-150"
            >
              <Search className="size-4 text-fg-3" strokeWidth={1.5} />
              <input
                type="search"
                aria-label="搜索文章"
                placeholder="搜索文章"
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                className="bg-transparent text-sm w-32 lg:w-44 outline-none text-fg placeholder:text-fg-3"
              />
            </form>

            <ThemeToggle />

            <button
              type="button"
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              className="lg:hidden inline-flex items-center justify-center size-9 rounded-lg text-fg-2 hover:text-fg hover:bg-raised transition-colors duration-150"
              aria-label={mobileMenuOpen ? '关闭菜单' : '打开菜单'}
              aria-expanded={mobileMenuOpen}
            >
              {mobileMenuOpen ? <X className="size-[18px]" strokeWidth={1.5} /> : <Menu className="size-[18px]" strokeWidth={1.5} />}
            </button>
          </div>
        </div>

        {mobileMenuOpen && (
          <div className="lg:hidden border-t border-line bg-canvas px-4 py-4 max-h-[calc(100vh-4rem)] overflow-y-auto">
            <form onSubmit={handleSearch} role="search" className="flex items-center gap-2 h-10 px-3 rounded-lg bg-raised border border-line mb-4">
              <Search className="size-4 text-fg-3" strokeWidth={1.5} />
              <input
                type="search"
                aria-label="搜索文章"
                placeholder="搜索文章"
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                className="bg-transparent text-sm w-full outline-none text-fg placeholder:text-fg-3"
              />
            </form>

            <nav className="flex flex-col gap-1" aria-label="栏目导航">
              <Link to="/" onClick={closeMenu} className={menuItemClass}>首页</Link>
              <Link to="/articles" onClick={closeMenu} className={menuItemClass}>全部文章</Link>
              {navigation.map(node => (
                <div key={node.code} className="flex flex-col gap-1">
                  <Link to={columnHref(node.code)} onClick={closeMenu} className={`${menuItemClass} text-fg`}>
                    {node.name}
                  </Link>
                  {node.children && node.children.length > 0 && (
                    <div className="ml-3 pl-2 border-l border-line flex flex-col gap-1">
                      {node.children.map(child => (
                        <Link key={child.code} to={columnHref(child.code)} onClick={closeMenu} className={menuItemClass}>
                          {child.name}
                        </Link>
                      ))}
                    </div>
                  )}
                </div>
              ))}
            </nav>
          </div>
        )}
      </header>
    </>
  );
});
