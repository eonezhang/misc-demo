import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ChevronDown, ExternalLink, Globe2, LogOut, Menu } from 'lucide-react';
import type { SiteRoleIdentity } from '../../../entities/session';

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

  return (
    <header className="sticky top-0 z-40 h-14 bg-white border-b border-[#e2e8df] px-4 sm:px-6 flex items-center justify-between gap-4">
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={onToggleSidebar}
          className="p-1.5 rounded-lg text-[#617366] hover:bg-forest-soft lg:hidden"
        >
          <Menu className="w-5 h-5" />
        </button>

        <Link to="/" className="flex items-center gap-2 font-bold text-base sm:text-lg tracking-tight">
          <span className="w-7 h-7 rounded-lg bg-forest text-white grid place-items-center text-sm font-serif">✳</span>
          <span className="font-serif font-bold text-ink hidden sm:inline">TripCRM CMS</span>
          <span className="text-xs text-[#829385] font-normal pl-2 border-l border-[#dee5dc]">内容管理后台</span>
        </Link>
      </div>

      <div className="flex items-center gap-3">
        {/* 站点切换器 */}
        <div
          className="relative"
          onMouseEnter={() => setSiteMenuOpen(true)}
          onMouseLeave={() => setSiteMenuOpen(false)}
        >
          <button
            type="button"
            onClick={() => setSiteMenuOpen(open => !open)}
            aria-expanded={siteMenuOpen}
            className="cursor-pointer flex items-center gap-2 bg-[#f0f4ec] hover:bg-[#e4ebde] text-xs font-semibold px-3 py-1.5 rounded-lg border border-[#d8e2d4] text-ink transition-colors"
          >
            <Globe2 className="w-3.5 h-3.5 text-forest" />
            <span>站点: <strong className="text-forest-dark">{siteName}</strong></span>
            <ChevronDown className="w-3 h-3 text-[#778a7a]" />
          </button>

          {siteMenuOpen && (
            <div className="absolute right-0 top-full w-56 pt-1 z-50">
              <div className="bg-white shadow-xl rounded-xl border border-[#dfe7dc] py-1.5">
                <div className="px-3 py-1 text-[10px] font-bold text-[#8ba08e] uppercase">切换管理站点</div>
                {sites.map(m => (
                  <button
                    key={m.siteCode}
                    type="button"
                    onClick={() => {
                      onSelectSite(m.siteCode);
                      setSiteMenuOpen(false);
                    }}
                    className={`cursor-pointer w-full text-left px-3 py-1.5 text-xs flex items-center justify-between hover:bg-forest-soft ${
                      currentSite === m.siteCode ? 'font-bold text-forest bg-forest-soft/60' : 'text-ink'
                    }`}
                  >
                    <span>{m.siteName || m.siteCode}</span>
                    <span className="text-[10px] bg-[#eef4ec] px-1.5 py-0.5 rounded text-[#58735b]">{m.role}</span>
                  </button>
                ))}
                {isSuperAdmin && (
                  <div className="border-t border-[#edf2ea] mt-1 pt-1">
                    <Link
                      to="/platform/sites"
                      onClick={() => setSiteMenuOpen(false)}
                      className="cursor-pointer block px-3 py-1.5 text-xs text-terracotta hover:bg-[#fbf4f0] font-medium"
                    >
                      + 管理全部站点与新建
                    </Link>
                  </div>
                )}
              </div>
            </div>
          )}
        </div>

        {/* 前台预览快捷入口 */}
        <a
          href={`http://localhost:5173/?site=${encodeURIComponent(currentSite)}`}
          target="_blank"
          rel="noreferrer"
          className="hidden sm:inline-flex items-center gap-1 text-xs text-forest hover:text-forest-dark px-2.5 py-1.5 rounded-lg border border-[#dce6d8] bg-white hover:bg-forest-soft transition-colors"
          title="新窗口打开前台预览"
        >
          <span>前台预览</span>
          <ExternalLink className="w-3 h-3" />
        </a>

        {/* 用户信息与登出 */}
        <div className="flex items-center gap-2.5 pl-2 border-l border-[#e2e9df] text-xs">
          <div className="text-right hidden sm:block">
            <div className="font-semibold text-ink leading-tight">{username}</div>
            <div className="text-[10px] text-terracotta font-bold">{roleLabel}</div>
          </div>

          <button
            type="button"
            onClick={onLogout}
            className="p-1.5 rounded-lg border border-[#dee6da] hover:bg-red-50 text-[#823232] transition-colors"
            title="退出登录"
          >
            <LogOut className="w-4 h-4" />
          </button>
        </div>
      </div>
    </header>
  );
};
