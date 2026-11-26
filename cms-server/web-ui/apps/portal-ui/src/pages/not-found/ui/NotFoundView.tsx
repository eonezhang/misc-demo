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
    <div className="shell py-[calc(var(--spacing)*64)] pb-[calc(var(--spacing)*96)] text-center select-none">
      {/* 404 艺术字 */}
      <div
        className="flex items-center justify-center gap-[calc(var(--spacing)*6)] mb-[calc(var(--spacing)*24)] text-[calc(var(--spacing)*88)] sm:text-[calc(var(--spacing)*120)] font-extrabold text-ink leading-none tracking-tighter"
        aria-hidden="true"
      >
        <span>4</span>
        <span className="relative text-accent">
          0
          <span className="absolute left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 w-[76%] h-[calc(var(--spacing)*12)] rounded-full border-[calc(var(--spacing)*3)] border-accent -rotate-24" />
        </span>
        <span>4</span>
      </div>

      <Eyebrow>Page not found</Eyebrow>
      <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*14)]">
        内容不在这个坐标
      </h1>
      <p className="text-sm sm:text-base text-ink-secondary max-w-md mx-auto leading-relaxed mb-[calc(var(--spacing)*32)]">
        页面可能已被移动、合并，或者输入的网址有误。你可以尝试搜索，或者从常用入口继续浏览。
      </p>

      {/* 搜索框 */}
      <form onSubmit={handleSearch} className="flex items-center gap-[calc(var(--spacing)*8)] max-w-md mx-auto mb-[calc(var(--spacing)*36)]">
        <div className="relative flex-1">
          <Search className="absolute left-[calc(var(--spacing)*14)] top-1/2 -translate-y-1/2 size-[calc(var(--spacing)*16)] text-ink-tertiary" />
          <input
            type="search"
            value={query}
            onChange={e => setQuery(e.target.value)}
            placeholder="搜索感兴趣的主题..."
            className="w-full h-[calc(var(--spacing)*44)] pl-[calc(var(--spacing)*40)] pr-[calc(var(--spacing)*12)] rounded-[calc(var(--spacing)*10)] border border-border-input bg-input text-ink text-sm "
          />
        </div>
        <button
          type="submit"
          className="min-h-[calc(var(--spacing)*44)] px-[calc(var(--spacing)*20)] rounded-[calc(var(--spacing)*10)] bg-accent text-on-accent text-xs font-semibold shadow-accent hover:bg-accent-hover cursor-pointer"
        >
          搜索
        </button>
      </form>

      {/* 快捷入口链接 */}
      <div className="flex flex-wrap justify-center gap-[calc(var(--spacing)*12)]">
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
