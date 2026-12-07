import React, { useEffect, useRef, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Bell, Check, ChevronDown, LogOut, Menu, Moon, Search, Sun } from 'lucide-react';
import type { SiteRoleIdentity } from '@/entities/session';
import { ui } from '@/shared/ui';

interface AdminHeaderViewProps {
  username: string | undefined;
  sites: SiteRoleIdentity[];
  currentSite: string;
  siteName: string;
  roleLabel: string;
  isSuperAdmin: boolean;
  sidebarExpanded: boolean;
  onSelectSite: (siteCode: string) => void;
  onLogout: () => void;
  onToggleSidebar: () => void;
}

const PAGE_LABELS: Record<string, string> = {
  '/dashboard': '概览',
  '/articles': '文章管理',
  '/articles/new': '新建文章',
  '/reviews': '文章审核',
  '/media': '媒体库',
  '/columns': '分类与标签',
  '/tags': '分类与标签',
  '/homepage-layout': '首页编排',
  '/site-config': '系统设置',
  '/site-members': '用户管理',
  '/site-roles': '站点角色',
  '/platform/sites': '站点管理',
  '/platform/staff': '用户管理',
  '/platform/roles': '角色与权限',
  '/platform/audit-logs': '审计日志',
};

export const AdminHeaderView: React.FC<AdminHeaderViewProps> = ({
  username,
  sites,
  currentSite,
  siteName,
  roleLabel,
  isSuperAdmin,
  sidebarExpanded,
  onSelectSite,
  onLogout,
  onToggleSidebar,
}) => {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const headerRef = useRef<HTMLElement>(null);
  const searchRef = useRef<HTMLInputElement>(null);
  const [openMenu, setOpenMenu] = useState<'site' | 'notification' | 'user' | null>(null);
  const [query, setQuery] = useState('');
  const [theme, setTheme] = useState<'light' | 'dark'>(() =>
    document.documentElement.dataset.themeResolved === 'dark' ? 'dark' : 'light'
  );

  useEffect(() => {
    document.documentElement.dataset.themeResolved = theme;
    try {
      localStorage.setItem('zhijian-theme', theme);
    } catch {
      // 主题仍在当前文档生效，不强依赖持久化存储。
    }
    const meta = document.querySelector<HTMLMetaElement>('meta[name="theme-color"]');
    if (meta) meta.content = theme === 'dark' ? '#151917' : '#fcfbf8';
  }, [theme]);

  useEffect(() => {
    const onPointer = (event: PointerEvent) => {
      if (!headerRef.current?.contains(event.target as Node)) setOpenMenu(null);
    };
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpenMenu(null);
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault();
        searchRef.current?.focus();
      }
    };
    document.addEventListener('pointerdown', onPointer);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('pointerdown', onPointer);
      document.removeEventListener('keydown', onKey);
    };
  }, []);

  const submitSearch = (event: React.FormEvent) => {
    event.preventDefault();
    const value = query.trim();
    navigate(value ? `/articles?search=${encodeURIComponent(value)}` : '/articles');
    setQuery('');
  };

  const currentLabel = PAGE_LABELS[pathname] ?? (pathname.includes('/edit') ? '编辑文章' : '后台管理');
  const avatarLabel = username?.slice(0, 1) || '管';

  return (
    <header
      ref={headerRef}
      className="sticky top-0 z-header flex h-[var(--layout-header-height)] items-center justify-between gap-[var(--spacing-20)] border-b border-border-subtle bg-bg-header px-[var(--spacing-16)] backdrop-blur-md sm:px-[var(--spacing-32)]"
    >
      <div className="flex min-w-0 items-center gap-[var(--spacing-14)]">
        <button
          type="button"
          onClick={onToggleSidebar}
          aria-label="展开或收起侧边栏"
          aria-expanded={sidebarExpanded}
          aria-controls="adminSidebar"
          className={`${ui.btnGhost} ${ui.icon}`}
        >
          <Menu className="size-[var(--icon-size-md)]" strokeWidth={1.8} aria-hidden="true" />
        </button>

        <div className="relative">
          <button
            type="button"
            onClick={() => setOpenMenu(menu => (menu === 'site' ? null : 'site'))}
            aria-expanded={openMenu === 'site'}
            aria-haspopup="dialog"
            className="flex h-[var(--button-height-md)] min-w-0 items-center gap-[var(--spacing-8)] rounded-md border border-border-subtle bg-surface px-[var(--spacing-10)] text-sm font-semibold text-ink hover:border-border-strong"
          >
            <span className="grid size-[var(--spacing-28)] shrink-0 place-items-center rounded-sm bg-aux-pink text-sm font-bold text-aux-pink-ink" aria-hidden="true">
              {siteName.slice(0, 1)}
            </span>
            <span className="max-w-[calc(var(--spacing)*160)] truncate">{siteName}</span>
            <ChevronDown className="size-[var(--icon-size-xs)] shrink-0 text-ink-tertiary" strokeWidth={1.8} aria-hidden="true" />
          </button>

          {openMenu === 'site' && (
            <div role="dialog" aria-label="切换站点" className="absolute left-0 top-[calc(100%+12px)] z-dropdown w-[min(360px,calc(100vw-32px))] overflow-hidden rounded-md border border-border-subtle bg-surface shadow-e3">
              <div className="border-b border-border-subtle px-[var(--spacing-16)] py-[var(--spacing-12)]">
                <h2 className="text-lg font-semibold text-ink">切换站点</h2>
                <p className="text-xs text-ink-tertiary">当前管理「{siteName}」</p>
              </div>
              <div role="menu" className="grid gap-[var(--spacing-2)] p-[var(--spacing-6)]">
                {sites.map(site => {
                  const selected = currentSite === site.siteCode;
                  return (
                    <button
                      key={site.siteCode}
                      type="button"
                      role="menuitemradio"
                      aria-checked={selected}
                      onClick={() => {
                        onSelectSite(site.siteCode);
                        setOpenMenu(null);
                      }}
                      className={`flex min-h-[var(--spacing-56)] w-full items-center gap-[var(--spacing-10)] rounded-md border px-[var(--spacing-12)] text-left ${selected ? 'border-border-subtle bg-surface-selected' : 'border-transparent hover:bg-surface-hover'}`}
                    >
                      <span className="grid size-[var(--spacing-28)] shrink-0 place-items-center rounded-sm bg-aux-blue text-sm font-bold text-aux-blue-ink" aria-hidden="true">
                        {(site.siteName || site.siteCode).slice(0, 1)}
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className="block truncate text-sm font-semibold text-ink">{site.siteName || site.siteCode}</span>
                        <span className="block truncate text-xs text-ink-tertiary">{site.siteCode}</span>
                      </span>
                      <Check className={`size-[var(--icon-size-xs)] shrink-0 text-accent ${selected ? '' : 'invisible'}`} strokeWidth={1.8} aria-hidden="true" />
                    </button>
                  );
                })}
              </div>
              {isSuperAdmin && (
                <div className="border-t border-border-subtle p-[var(--spacing-8)] text-center">
                  <Link to="/platform/sites" onClick={() => setOpenMenu(null)} className="text-sm font-semibold text-ink-secondary hover:text-accent">管理全部站点</Link>
                </div>
              )}
            </div>
          )}
        </div>

        <div className="hidden min-w-0 items-center gap-[var(--spacing-10)] text-md text-ink-tertiary md:flex" aria-label="当前位置">
          <span className="truncate">{siteName}</span>
          <span className="text-border-strong">/</span>
          <strong className="font-semibold text-ink">{currentLabel}</strong>
        </div>
      </div>

      <div className="flex shrink-0 items-center gap-[var(--spacing-8)] sm:gap-[var(--spacing-10)]">
        <form onSubmit={submitSearch} className="hidden h-[var(--button-height-md)] min-w-[calc(var(--spacing)*260)] items-center gap-[var(--spacing-8)] rounded-md border border-border-subtle bg-input px-[var(--spacing-12)] focus-within:border-border-focus xl:flex">
          <Search className="size-[var(--icon-size-xs)] shrink-0 text-ink-tertiary" strokeWidth={1.8} aria-hidden="true" />
          <input
            ref={searchRef}
            type="search"
            value={query}
            onChange={event => setQuery(event.target.value)}
            placeholder="搜索文章、标签…"
            aria-label="全局搜索"
            className="min-w-0 flex-1 bg-transparent text-sm text-ink placeholder:text-ink-placeholder"
          />
          <kbd className="rounded-xs border border-border-subtle px-[var(--spacing-6)] py-[var(--spacing-2)] text-2xs text-ink-tertiary">⌘ K</kbd>
        </form>

        <div className="relative">
          <button type="button" onClick={() => setOpenMenu(menu => (menu === 'notification' ? null : 'notification'))} aria-label="通知" aria-expanded={openMenu === 'notification'} className={`${ui.btnGhost} ${ui.icon}`}>
            <Bell className="size-[var(--icon-size-sm)]" strokeWidth={1.8} aria-hidden="true" />
          </button>
          {openMenu === 'notification' && (
            <div role="dialog" aria-label="消息通知" className="absolute right-0 top-[calc(100%+12px)] z-dropdown w-[min(360px,calc(100vw-32px))] rounded-md border border-border-subtle bg-surface shadow-e3">
              <div className="border-b border-border-subtle px-[var(--spacing-16)] py-[var(--spacing-12)]">
                <h2 className="text-lg font-semibold text-ink">消息通知</h2>
                <p className="text-xs text-ink-tertiary">当前没有未读消息</p>
              </div>
              <p className="px-[var(--spacing-16)] py-[var(--spacing-40)] text-center text-sm text-ink-tertiary">暂无消息</p>
            </div>
          )}
        </div>

        <button type="button" onClick={() => setTheme(value => (value === 'dark' ? 'light' : 'dark'))} aria-label={theme === 'dark' ? '切换浅色模式' : '切换深色模式'} aria-pressed={theme === 'dark'} className={`${ui.btnGhost} ${ui.icon}`}>
          {theme === 'dark' ? <Moon className="size-[var(--icon-size-sm)]" strokeWidth={1.8} aria-hidden="true" /> : <Sun className="size-[var(--icon-size-sm)]" strokeWidth={1.8} aria-hidden="true" />}
        </button>

        <div className="relative">
          <button type="button" onClick={() => setOpenMenu(menu => (menu === 'user' ? null : 'user'))} aria-label="账号菜单" aria-expanded={openMenu === 'user'} className="grid size-[var(--spacing-40)] place-items-center rounded-circle bg-accent text-sm font-bold text-on-accent">
            {avatarLabel}
          </button>
          {openMenu === 'user' && (
            <div role="dialog" aria-label="账号菜单" className="absolute right-0 top-[calc(100%+12px)] z-dropdown w-[256px] overflow-hidden rounded-md border border-border-subtle bg-surface shadow-e3">
              <div className="flex items-center gap-[var(--spacing-12)] border-b border-border-subtle p-[var(--spacing-16)]">
                <span className="grid size-[var(--spacing-40)] shrink-0 place-items-center rounded-circle bg-accent text-on-accent">{avatarLabel}</span>
                <span className="min-w-0">
                  <strong className="block truncate text-md text-ink">{username || '管理员'}</strong>
                  <small className="block text-xs text-ink-tertiary">{roleLabel}</small>
                </span>
              </div>
              <button type="button" onClick={onLogout} className="flex min-h-[var(--button-height-md)] w-full items-center gap-[var(--spacing-10)] px-[var(--spacing-16)] text-sm text-danger hover:bg-danger-surface">
                <LogOut className="size-[var(--icon-size-xs)]" strokeWidth={1.8} aria-hidden="true" />
                退出登录
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
};
