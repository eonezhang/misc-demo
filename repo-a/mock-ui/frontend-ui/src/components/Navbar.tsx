import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Search, Menu, X, ChevronDown } from 'lucide-react';
import { NavigationNode, PublicSiteConfig } from '../api/types';
import { SiteSwitcher } from './SiteSwitcher';

interface NavbarProps {
  siteCode: string;
  config: PublicSiteConfig;
  navigation: NavigationNode[];
  onSelectSite: (code: string) => void;
}

export const Navbar: React.FC<NavbarProps> = React.memo(({
  siteCode,
  config,
  navigation,
  onSelectSite,
}) => {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const navigate = useNavigate();

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    if (searchQuery.trim()) {
      navigate(`/articles?q=${encodeURIComponent(searchQuery.trim())}`);
      setMobileMenuOpen(false);
    }
  };

  const siteTitle = config.siteName || siteCode;
  const tagline = config.tagline || '让好内容从容发生';

  return (
    <>
      {/* 顶部公告栏 */}
      <div className="bg-[#edf2e6] border-b border-[#e1e9db] text-center text-[11px] font-semibold tracking-wider text-[#486349] py-1.5 px-4 flex items-center justify-between">
        <span className="hidden sm:inline">✳ {tagline}</span>
        <span className="sm:hidden font-serif">✳ {siteTitle}</span>
        <div className="ml-auto flex items-center gap-3">
          <SiteSwitcher currentSite={siteCode} onSelectSite={onSelectSite} />
        </div>
      </div>

      {/* 主导航条 */}
      <header className="sticky top-0 z-40 bg-[#fffefb]/95 backdrop-blur-md border-b border-[#e7ebe0]">
        <div className="max-w-[1500px] mx-auto px-4 sm:px-6 lg:px-10 h-16 sm:h-20 flex items-center justify-between gap-6">
          {/* Logo与站名 */}
          <Link to="/" className="flex items-center gap-2.5 shrink-0 group">
            <span className="text-[#678e5f] text-2xl sm:text-3xl font-serif">✳</span>
            <div className="leading-tight">
              <span className="font-serif text-xl sm:text-2xl font-bold tracking-tight text-ink group-hover:text-forest transition-colors">
                {siteTitle}
              </span>
              <span className="hidden md:block text-[11px] text-[#869987] font-medium tracking-wide">
                {tagline}
              </span>
            </div>
          </Link>

          {/* 桌面端栏目导航 */}
          <nav className="hidden lg:flex items-center gap-7 text-sm font-semibold text-[#546b57]">
            <Link to="/" className="hover:text-forest transition-colors py-2">
              首页
            </Link>
            <Link to="/articles" className="hover:text-forest transition-colors py-2">
              全部文章
            </Link>

            {navigation.map(node => (
              <div key={node.code} className="relative group">
                <Link
                  to={`/articles?column=${encodeURIComponent(node.code)}`}
                  className="flex items-center gap-1 hover:text-forest transition-colors py-2"
                >
                  <span>{node.name}</span>
                  {node.children && node.children.length > 0 && (
                    <ChevronDown className="w-3.5 h-3.5 text-[#8ca08d] group-hover:rotate-180 transition-transform" />
                  )}
                </Link>

                {node.children && node.children.length > 0 && (
                  <div className="absolute top-full left-0 w-44 bg-white shadow-xl rounded-xl border border-[#e5ece1] py-2 px-1 hidden group-hover:block z-50">
                    <Link
                      to={`/articles?column=${encodeURIComponent(node.code)}`}
                      className="block px-3 py-1.5 text-xs text-[#718573] hover:bg-forest-soft rounded-lg font-medium"
                    >
                      全部 {node.name}
                    </Link>
                    <div className="border-t border-[#edf2ea] my-1" />
                    {node.children.map(child => (
                      <Link
                        key={child.code}
                        to={`/articles?column=${encodeURIComponent(child.code)}`}
                        className="block px-3 py-1.5 text-xs text-ink hover:bg-forest-soft rounded-lg font-medium"
                      >
                        {child.name}
                      </Link>
                    ))}
                  </div>
                )}
              </div>
            ))}
          </nav>

          {/* 搜索框与移动端菜单按钮 */}
          <div className="flex items-center gap-3">
            <form onSubmit={handleSearch} className="hidden sm:flex items-center gap-2 bg-[#f4f6ef] rounded-full px-3.5 py-2 border border-[#e1e7dc] focus-within:border-forest transition-colors">
              <Search className="w-4 h-4 text-[#798e7c]" />
              <input
                type="search"
                placeholder="搜索文章..."
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                className="bg-transparent text-xs w-28 lg:w-40 outline-none text-ink placeholder:text-[#8e9e8f]"
              />
            </form>

            <button
              type="button"
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              className="lg:hidden p-2 rounded-lg text-ink hover:bg-forest-soft"
              aria-label="打开菜单"
            >
              {mobileMenuOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
            </button>
          </div>
        </div>

        {/* 移动端抽屉菜单 */}
        {mobileMenuOpen && (
          <div className="lg:hidden border-t border-[#e5ebe0] bg-[#fffefb] px-4 py-5 shadow-2xl max-h-[calc(100vh-4rem)] overflow-y-auto">
            <form onSubmit={handleSearch} className="flex items-center gap-2 bg-[#f4f6ef] rounded-lg px-3 py-2.5 mb-4 border border-[#e1e7dc]">
              <Search className="w-4 h-4 text-[#798e7c]" />
              <input
                type="search"
                placeholder="搜索标题或关键词..."
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                className="bg-transparent text-sm w-full outline-none text-ink"
              />
            </form>

            <nav className="space-y-1.5 text-sm font-medium">
              <Link
                to="/"
                onClick={() => setMobileMenuOpen(false)}
                className="block px-3 py-2 rounded-lg hover:bg-forest-soft"
              >
                首页
              </Link>
              <Link
                to="/articles"
                onClick={() => setMobileMenuOpen(false)}
                className="block px-3 py-2 rounded-lg hover:bg-forest-soft"
              >
                全部文章
              </Link>
              {navigation.map(node => (
                <div key={node.code} className="space-y-1 pl-1">
                  <Link
                    to={`/articles?column=${encodeURIComponent(node.code)}`}
                    onClick={() => setMobileMenuOpen(false)}
                    className="block px-3 py-2 rounded-lg font-semibold text-forest-dark hover:bg-forest-soft"
                  >
                    {node.name}
                  </Link>
                  {node.children && (
                    <div className="pl-4 border-l-2 border-[#e7eee4] space-y-1">
                      {node.children.map(child => (
                        <Link
                          key={child.code}
                          to={`/articles?column=${encodeURIComponent(child.code)}`}
                          onClick={() => setMobileMenuOpen(false)}
                          className="block px-2.5 py-1 text-xs text-[#5f7461] hover:text-forest"
                        >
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
