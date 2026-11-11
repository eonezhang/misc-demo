import React, { useState } from 'react';
import { Outlet, Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import {
  LayoutDashboard,
  FileText,
  CheckSquare,
  Image,
  FolderTree,
  Tags,
  Sliders,
  LayoutTemplate,
  Users,
  Globe2,
  ShieldCheck,
  KeyRound,
  FileClock,
  LogOut,
  ExternalLink,
  ChevronDown,
  Menu,
} from 'lucide-react';

export const AdminLayout: React.FC = () => {
  const {
    identity,
    currentSite,
    setCurrentSite,
    roleInCurrentSite,
    hasPermission,
    isSuperAdmin,
    logout,
  } = useAuth();

  const location = useLocation();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const [siteMenuOpen, setSiteMenuOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const userSites = identity?.sites ?? identity?.siteMemberships ?? [];
  const currentMembership = userSites.find(m => m.siteCode === currentSite);
  const siteName = currentMembership?.siteName || currentMembership?.siteCode || currentSite;

  const isActive = (path: string) => {
    if (path === '/') return location.pathname === '/';
    return location.pathname.startsWith(path);
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#f7f8f4] text-[#263b30]">
      {/* 顶部全局导航栏 */}
      <header className="sticky top-0 z-40 h-14 bg-white border-b border-[#e2e8df] px-4 sm:px-6 flex items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => setSidebarOpen(!sidebarOpen)}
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
                  {userSites.map(m => (
                    <button
                      key={m.siteCode}
                      type="button"
                      onClick={() => {
                        setCurrentSite(m.siteCode);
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
              <div className="font-semibold text-ink leading-tight">{identity?.username}</div>
              <div className="text-[10px] text-terracotta font-bold">
                {isSuperAdmin ? 'PLATFORM SUPER_ADMIN' : roleInCurrentSite || 'MEMBER'}
              </div>
            </div>

            <button
              type="button"
              onClick={handleLogout}
              className="p-1.5 rounded-lg border border-[#dee6da] hover:bg-red-50 text-[#823232] transition-colors"
              title="退出登录"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>
        </div>
      </header>

      {/* 主工作区 */}
      <div className="flex-1 flex min-w-0">
        {/* 侧边导航栏 */}
        <aside
          className={`bg-white border-r border-[#e2e8df] w-56 flex-shrink-0 flex flex-col justify-between p-4 py-6 transition-all z-30 ${
            sidebarOpen ? 'block' : 'hidden lg:block'
          }`}
        >
          <div className="space-y-6">
            {/* 工作空间 */}
            <div className="space-y-1">
              <div className="px-3 text-[11px] font-bold text-[#8da090] tracking-wider uppercase mb-2">
                工作空间
              </div>
              <Link
                to="/"
                className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                  isActive('/') && location.pathname === '/'
                    ? 'bg-forest text-white'
                    : 'text-[#4f6353] hover:bg-forest-soft'
                }`}
              >
                <LayoutDashboard className="w-4 h-4" />
                <span>管理概览</span>
              </Link>

              {(hasPermission('article:create') || hasPermission('article:readAny')) && (
                <Link
                  to="/articles"
                  className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                    isActive('/articles') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                  }`}
                >
                  <FileText className="w-4 h-4" />
                  <span>文章管理</span>
                </Link>
              )}

              {(hasPermission('article:approve') || hasPermission('article:reject')) && (
                <Link
                  to="/reviews"
                  className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                    isActive('/reviews') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                  }`}
                >
                  <CheckSquare className="w-4 h-4" />
                  <span>审校队列</span>
                </Link>
              )}

              {(hasPermission('media:upload') || hasPermission('media:readAny')) && (
                <Link
                  to="/media"
                  className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                    isActive('/media') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                  }`}
                >
                  <Image className="w-4 h-4" />
                  <span>媒体素材库</span>
                </Link>
              )}

              {hasPermission('column:manage') && (
                <Link
                  to="/columns"
                  className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                    isActive('/columns') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                  }`}
                >
                  <FolderTree className="w-4 h-4" />
                  <span>栏目管理</span>
                </Link>
              )}

              {(hasPermission('tag:attach') || hasPermission('tag:rename')) && (
                <Link
                  to="/tags"
                  className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                    isActive('/tags') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                  }`}
                >
                  <Tags className="w-4 h-4" />
                  <span>标签治理</span>
                </Link>
              )}
            </div>

            {/* 站点设置 (ADMIN) */}
            {(hasPermission('siteConfig:manage') || hasPermission('staffAccount:manage')) && (
              <div className="space-y-1">
                <div className="px-3 text-[11px] font-bold text-[#8da090] tracking-wider uppercase mb-2">
                  站点设置
                </div>
                {hasPermission('siteConfig:manage') && (
                  <>
                    <Link
                      to="/homepage-layout"
                      className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                        isActive('/homepage-layout') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                      }`}
                    >
                      <LayoutTemplate className="w-4 h-4" />
                      <span>首页版式编排</span>
                    </Link>
                    <Link
                      to="/config"
                      className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                        isActive('/config') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                      }`}
                    >
                      <Sliders className="w-4 h-4" />
                      <span>站点参数配置</span>
                    </Link>
                  </>
                )}
                {hasPermission('staffAccount:manage') && (
                  <Link
                    to="/members"
                    className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                      isActive('/members') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                    }`}
                  >
                    <Users className="w-4 h-4" />
                    <span>本站成员权限</span>
                  </Link>
                )}
              </div>
            )}

            {/* 平台治理 (SUPER_ADMIN 独占) */}
            {isSuperAdmin && (
              <div className="space-y-1 pt-2 border-t border-[#edf2eb]">
                <div className="px-3 text-[11px] font-bold text-terracotta tracking-wider uppercase mb-2">
                  平台治理 (超管)
                </div>
                <Link
                  to="/platform/sites"
                  className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                    isActive('/platform/sites') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                  }`}
                >
                  <Globe2 className="w-4 h-4" />
                  <span>站点管理</span>
                </Link>
                <Link
                  to="/platform/staff"
                  className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                    isActive('/platform/staff') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                  }`}
                >
                  <ShieldCheck className="w-4 h-4" />
                  <span>全局员工账号</span>
                </Link>
                <Link
                  to="/platform/roles"
                  className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                    isActive('/platform/roles') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                  }`}
                >
                  <KeyRound className="w-4 h-4" />
                  <span>角色权限矩阵</span>
                </Link>
                <Link
                  to="/platform/audit-logs"
                  className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                    isActive('/platform/audit-logs') ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
                  }`}
                >
                  <FileClock className="w-4 h-4" />
                  <span>安全审计日志</span>
                </Link>
              </div>
            )}
          </div>

          <div className="p-3 bg-[#f2f6ee] rounded-xl text-[11px] text-[#697d6c]">
            <p className="font-semibold text-forest-dark mb-1">用心记录每一天</p>
            <p>基于领域驱动设计架构构建的高效内容工作室。</p>
          </div>
        </aside>

        {/* 页面主视图 */}
        <main className="flex-1 p-6 sm:p-8 overflow-y-auto max-w-[1400px]">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
