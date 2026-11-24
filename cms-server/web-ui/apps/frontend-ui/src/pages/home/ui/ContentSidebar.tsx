import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Flame } from 'lucide-react';
import type { ShowcaseArticle } from '../model/mockData';

interface ContentSidebarProps {
  hotArticles: ShowcaseArticle[];
}

export const ContentSidebar: React.FC<ContentSidebarProps> = ({ hotArticles }) => {
  return (
    <aside className="grid gap-[16px] lg:sticky lg:top-[96px] select-none">
      {/* 侧栏卡片 1：关于知间 */}
      <div className="p-[22px] rounded-[16px] bg-aux-pink text-ink border border-transparent shadow-sm">
        <h3 className="text-[17px] font-bold text-aux-pink-ink mb-[12px]">关于知间</h3>
        <p className="text-sm text-ink-secondary leading-relaxed mb-[16px]">
          把值得读的内容，留给愿意慢下来的人。我们相信好文章值得被更多人认真读完。
        </p>
        <Link
          to="/about"
          className="inline-flex items-center gap-1 text-sm font-bold text-accent hover:underline underline-offset-4"
        >
          了解我们的办刊理念
          <ArrowRight className="size-[15px]" strokeWidth={2} aria-hidden="true" />
        </Link>
      </div>

      {/* 侧栏卡片 2：24 小时热读榜 */}
      <div className="p-[22px] rounded-[16px] bg-surface border border-border-subtle shadow-e1">
        <div className="flex items-center justify-between gap-2 mb-[16px]">
          <h3 className="text-[17px] font-bold text-ink">24 小时热读榜</h3>
          <Flame className="size-[18px] text-accent" strokeWidth={2} aria-hidden="true" />
        </div>
        <ol className="list-none p-0 m-0 grid gap-[14px]">
          {hotArticles.slice(0, 5).map((article, index) => (
            <li key={article.id} className="grid grid-cols-[24px_1fr] gap-[10px] text-sm items-start">
              <span className="font-extrabold text-accent text-base tabular-nums">
                {index + 1}
              </span>
              <div>
                <Link
                  to={`/articles/${article.slug}`}
                  className="font-medium text-ink hover:text-accent transition-colors line-clamp-2 leading-snug"
                >
                  {article.title}
                </Link>
                <div className="flex items-center gap-2 text-2xs text-ink-tertiary mt-1 tabular-nums">
                  <span>{article.category}</span>
                  <span>·</span>
                  <span>{article.hot}℃ 热度</span>
                </div>
              </div>
            </li>
          ))}
        </ol>
      </div>

      {/* 侧栏卡片 3：邮件订阅引导 */}
      <div className="p-[22px] rounded-[16px] bg-aux-mint text-ink border border-transparent shadow-sm">
        <h3 className="text-[17px] font-bold text-aux-mint-ink mb-[12px]">邮件订阅</h3>
        <p className="text-sm text-ink-secondary leading-relaxed mb-[16px]">
          每周五为你寄送一篇精选慢读，不打扰，也不错过生活的美好。
        </p>
        <Link
          to="/subscribe"
          className="inline-flex items-center justify-center w-full min-h-[38px] px-4 rounded-[10px] text-xs font-bold bg-accent text-on-accent shadow-accent hover:bg-accent-hover transition-colors"
        >
          免费订阅周刊
        </Link>
      </div>
    </aside>
  );
};
