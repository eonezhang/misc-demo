import React, { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { Check, ChevronDown, ExternalLink, LogOut, Menu } from 'lucide-react';
import type { SiteRoleIdentity } from '@/entities/session';
import { ui } from '@/shared/ui';

interface AdminHeaderViewProps {
  username: string | undefined;
  sites: SiteRoleIdentity[];
  currentSite: string;
  siteName: string;
  roleLabel: string;
  isSuperAdmin: boolean;
  onSelectSite: (siteCode: string) => void;
  onLogout: () => void;
  onToggleSidebar: () => void;
}

export const AdminHeaderView: React.FC<AdminHeaderViewProps> = ({
  username,
  sites,
  currentSite,
  siteName,
  roleLabel,
  isSuperAdmin,
  onSelectSite,
  onLogout,
  onToggleSidebar,
}) => {
  const [siteMenuOpen, setSiteMenuOpen] = useState(false);
  const menuRef = useRef<HTMLDivElement>(null);

  // 点击外部或按 Esc 关闭站点菜单
  useEffect(() => {
    if (!siteMenuOpen) return;
    const onPointer = (e: PointerEvent) => {
      if (!menuRef.current?.contains(e.target as Node)) setSiteMenuOpen(false);
    };
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && setSiteMenuOpen(false);
    document.addEventListener('pointerdown', onPointer);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('pointerdown', onPointer);
      document.removeEventListener('keydown', onKey);
    };
  }, [siteMenuOpen]);

  return (
    <header className="sticky top-0 z-40 h-[var(--spacing-56)] bg-surface border-b border-line px-[var(--spacing-8)] sm:px-[var(--spacing-24)] flex items-center justify-between gap-[var(--spacing-8)] sm:gap-[var(--spacing-16)]">
      <div className="flex items-center gap-[var(--spacing-8)] sm:gap-[var(--spacing-12)]">
        <button
          type="button"
          onClick={onToggleSidebar}
          aria-label="展开导航"
          className={`${ui.btnGhost} ${ui.icon} lg:hidden`}
        >
          <Menu className="w-[18px] h-[18px]" strokeWidth={1.5} />
        </button>

        <Link to="/" className="flex items-center gap-[var(--spacing-10)]">
          <span
            aria-hidden
            className="w-[var(--spacing-28)] h-[var(--spacing-28)] rounded-lg bg-forest text-white grid place-items-center font-serif text-sm font-semibold"
          >
            T
          </span>
          <span className="font-serif text-base font-semibold text-fg hidden sm:inline">TripCRM CMS</span>
          <span className="text-meta text-fg-3 pl-[var(--spacing-10)] border-l border-line">内容管理后台</span>
        </Link>
      </div>

      <div className="flex items-center gap-[var(--spacing-8)]">
        {/* 站点切换器 */}
        <div className="relative" ref={menuRef}>
          <button
            type="button"
            onClick={() => setSiteMenuOpen(open => !open)}
            aria-expanded={siteMenuOpen}
            aria-haspopup="menu"
            className={`${ui.btnSecondary} ${ui.sm} min-w-0`}
          >
            <span className="hidden text-fg-3 sm:inline">站点</span>
            <span className="truncate text-fg">{siteName}</span>
            <ChevronDown className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3" strokeWidth={1.5} />
          </button>

          {siteMenuOpen && (
            <div
              role="menu"
              className="absolute right-0 top-full mt-[var(--spacing-4)] w-[calc(var(--spacing)*256)] z-50 rounded-xl bg-surface border border-line shadow-[0_8px_24px_rgba(0,0,0,0.08)] p-[var(--spacing-4)] animate-[menu-in_180ms_var(--ease-out)]"
            >
              <div className="px-[var(--spacing-12)] pt-[var(--spacing-8)] pb-[var(--spacing-4)] text-xs text-fg-3">切换站点</div>
              {sites.map(m => {
                const selected = currentSite === m.siteCode;
                return (
                  <button
                    key={m.siteCode}
                    type="button"
                    role="menuitemradio"
                    aria-checked={selected}
                    onClick={() => {
                      onSelectSite(m.siteCode);
                      setSiteMenuOpen(false);
                    }}
                    className={`w-full h-[calc(var(--spacing)*36)] px-[var(--spacing-12)] rounded-lg flex items-center gap-[var(--spacing-8)] text-sm text-left transition-colors cursor-pointer hover:bg-raised ${
                      selected ? 'text-fg' : 'text-fg-2'
                    }`}
                  >
                    <Check className={`w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0 ${selected ? 'text-forest' : 'invisible'}`} strokeWidth={1.5} />
                    <span className="flex-1 truncate">{m.siteName || m.siteCode}</span>
                    <span className={ui.mono}>{m.role}</span>
                  </button>
                );
              })}
              {isSuperAdmin && (
                <div className="border-t border-line mt-[var(--spacing-4)] pt-[var(--spacing-4)]">
                  <Link
                    to="/platform/sites"
                    onClick={() => setSiteMenuOpen(false)}
                    className="flex h-[calc(var(--spacing)*36)] items-center px-[var(--spacing-12)] pl-[calc(var(--spacing)*36)] rounded-lg text-sm text-fg-2 hover:bg-raised hover:text-fg transition-colors"
                  >
                    管理全部站点
                  </Link>
                </div>
              )}
            </div>
          )}
        </div>

        {/* 前台预览快捷入口 */}
        <a
          href={`http://localhost:5173/?site=${encodeURIComponent(currentSite)}`}
          target="_blank"
          rel="noreferrer"
          className={`${ui.btnGhost} ${ui.sm} hidden! sm:inline-flex!`}
          title="在新窗口打开前台"
        >
          <span>前台预览</span>
          <ExternalLink className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
        </a>

        {/* 用户信息与登出 */}
        <div className="flex items-center gap-[var(--spacing-12)] sm:ml-[var(--spacing-4)] sm:border-l sm:border-line sm:pl-[var(--spacing-12)]">
          <div className="text-right hidden sm:block leading-tight">
            <div className="text-sm text-fg">{username}</div>
            <div className="text-xs text-fg-3">{roleLabel}</div>
          </div>

          <button
            type="button"
            onClick={onLogout}
            aria-label="退出登录"
            title="退出登录"
            className={`${ui.btnGhost} ${ui.icon}`}
          >
            <LogOut className="w-[18px] h-[18px]" strokeWidth={1.5} />
          </button>
        </div>
      </div>
    </header>
  );
};
