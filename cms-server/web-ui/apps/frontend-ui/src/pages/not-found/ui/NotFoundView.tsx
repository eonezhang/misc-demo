import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Search } from 'lucide-react';
import { Eyebrow, buttonClass } from '../../../shared/ui';

export const NotFoundView: React.FC = () => {
  const [query, setQuery] = useState('');
  const navigate = useNavigate();

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    if (query.trim()) {
      navigate(`/search?q=${encodeURIComponent(query.trim())}`);
    }
  };

  return (
    <div className="w-[min(calc(100%-48px),1200px)] mx-auto py-[64px] pb-[96px] text-center select-none">
      {/* 404 艺术字 */}
      <div
        className="flex items-center justify-center gap-[6px] mb-[24px] text-[88px] sm:text-[120px] font-extrabold text-ink leading-none tracking-tighter"
        aria-hidden="true"
      >
        <span>4</span>
        <span className="relative text-accent">
          0
          <span className="absolute left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 w-[76%] h-[12px] rounded-full border-[3px] border-accent -rotate-24" />
        </span>
        <span>4</span>
      </div>

      <Eyebrow>Page not found</Eyebrow>
      <h1 className="text-3xl sm:text-4xl font-extrabold text-ink mb-[14px]">
        内容不在这个坐标
      </h1>
      <p className="text-sm sm:text-base text-ink-secondary max-w-md mx-auto leading-relaxed mb-[32px]">
        页面可能已被移动、合并，或者输入的网址有误。你可以尝试搜索，或者从常用入口继续浏览。
      </p>

      {/* 搜索框 */}
      <form onSubmit={handleSearch} className="flex items-center gap-2 max-w-md mx-auto mb-[36px]">
        <div className="relative flex-1">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 size-4 text-ink-tertiary" />
          <input
            type="search"
            value={query}
            onChange={e => setQuery(e.target.value)}
            placeholder="搜索感兴趣的主题..."
            className="w-full h-[44px] pl-10 pr-3 rounded-[10px] border border-border-input bg-input text-ink text-sm outline-none"
          />
        </div>
        <button
          type="submit"
          className="min-h-[44px] px-5 rounded-[10px] bg-accent text-on-accent text-xs font-semibold shadow-accent hover:bg-accent-hover cursor-pointer"
        >
          搜索
        </button>
      </form>

      {/* 快捷入口链接 */}
      <div className="flex flex-wrap justify-center gap-[12px]">
        <Link to="/" className={buttonClass('primary')}>
          返回知间首页
        </Link>
        <Link to="/columns" className={buttonClass('secondary')}>
          浏览全部栏目
        </Link>
        <Link to="/category" className={buttonClass('secondary')}>
          主题分类
        </Link>
        <Link to="/archive" className={buttonClass('secondary')}>
          文章归档
        </Link>
      </div>
    </div>
  );
};
