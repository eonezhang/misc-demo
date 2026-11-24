import React from 'react';
import { Link } from 'react-router-dom';
import { Eyebrow, CountPill } from '../../../shared/ui';
import { TAGS, AUTHORS } from '../../../entities/content/model/contentData';
import type { ShowcaseArticle } from '../../home/model/mockData';

interface SitemapViewProps {
  articles: ShowcaseArticle[];
}

const authors = Object.values(AUTHORS);

export const SitemapView: React.FC<SitemapViewProps> = ({ articles }) => {
  return (
    <div className="w-[min(calc(100%-48px),1200px)] mx-auto py-[46px] pb-[80px]">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[10px] text-xs text-ink-tertiary mb-[30px] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">站点地图</span>
      </nav>

      {/* 头部标题 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[24px] pb-[34px] border-b border-border-subtle">
        <div>
          <Eyebrow>Sitemap</Eyebrow>
          <h1 className="text-3xl sm:text-4xl lg:text-[42px] font-extrabold text-ink mb-[10px] tracking-tight">
            站点地图
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            全站内容的一页式索引，按栏目、标签、作者与文章整理，方便快速定位。
          </p>
        </div>
        <CountPill>{articles.length} 篇文章</CountPill>
      </div>

      {/* 区块 1：主要页面导航 */}
      <section className="py-[36px] border-b border-border-subtle" aria-labelledby="sitemapPages">
        <div className="mb-[20px]">
          <Eyebrow>Pages</Eyebrow>
          <h2 id="sitemapPages" className="text-xl sm:text-2xl font-bold text-ink">
            主要页面
          </h2>
        </div>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-[16px]">
          <div className="p-[22px] rounded-[16px] border border-border-subtle bg-surface shadow-e1">
            <h3 className="text-sm font-bold text-ink mb-3">浏览内容</h3>
            <div className="flex flex-wrap gap-2 text-xs">
              <Link to="/" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">首页</Link>
              <Link to="/columns" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">栏目浏览</Link>
              <Link to="/category" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">主题分类</Link>
              <Link to="/tag" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">标签聚合</Link>
              <Link to="/archive" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">文章归档</Link>
              <Link to="/search" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">搜索中心</Link>
            </div>
          </div>

          <div className="p-[22px] rounded-[16px] border border-border-subtle bg-surface shadow-e1">
            <h3 className="text-sm font-bold text-ink mb-3">账号与服务</h3>
            <div className="flex flex-wrap gap-2 text-xs">
              <Link to="/account" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">个人中心</Link>
              <Link to="/login" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">用户登录</Link>
              <Link to="/register" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">免费注册</Link>
              <Link to="/forgot" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">找回密码</Link>
              <Link to="/subscribe" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">邮件订阅</Link>
            </div>
          </div>

          <div className="p-[22px] rounded-[16px] border border-border-subtle bg-surface shadow-e1">
            <h3 className="text-sm font-bold text-ink mb-3">关于与规则</h3>
            <div className="flex flex-wrap gap-2 text-xs">
              <Link to="/about" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">关于知间</Link>
              <Link to="/contact" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">联系我们</Link>
              <Link to="/legal?doc=terms" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">用户协议</Link>
              <Link to="/legal?doc=privacy" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">隐私政策</Link>
              <Link to="/sitemap" className="px-3 py-1.5 rounded-full border border-border-subtle hover:border-accent hover:text-accent">站点地图</Link>
            </div>
          </div>
        </div>
      </section>

      {/* 区块 2：按标签浏览 */}
      <section className="py-[36px] border-b border-border-subtle" aria-labelledby="sitemapTags">
        <div className="mb-[20px]">
          <Eyebrow>Tags</Eyebrow>
          <h2 id="sitemapTags" className="text-xl sm:text-2xl font-bold text-ink">
            按标签浏览
          </h2>
        </div>
        <div className="flex flex-wrap gap-2">
          {TAGS.map(t => (
            <Link
              key={t.label}
              to={`/tag?label=${encodeURIComponent(t.label)}`}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full text-xs border border-border-subtle bg-surface text-ink hover:border-accent hover:text-accent transition-colors"
            >
              <span>#{t.label}</span>
              <span className="text-2xs text-ink-tertiary">({t.count})</span>
            </Link>
          ))}
        </div>
      </section>

      {/* 区块 3：按作者浏览 */}
      <section className="py-[36px] border-b border-border-subtle" aria-labelledby="sitemapAuthors">
        <div className="mb-[20px]">
          <Eyebrow>Authors</Eyebrow>
          <h2 id="sitemapAuthors" className="text-xl sm:text-2xl font-bold text-ink">
            按作者浏览
          </h2>
        </div>
        <div className="flex flex-wrap gap-3">
          {authors.map(a => (
            <Link
              key={a.id}
              to={`/author/${a.id}`}
              className="inline-flex items-center gap-2 px-3.5 py-2 rounded-full text-xs font-medium border border-border-subtle bg-surface text-ink hover:border-accent hover:text-accent transition-colors"
            >
              <span className="size-5 rounded-full grid place-items-center bg-aux-pink text-aux-pink-ink font-bold text-2xs">
                {a.avatarChar}
              </span>
              <span>{a.name}</span>
            </Link>
          ))}
        </div>
      </section>

      {/* 区块 4：全部文章清单 */}
      <section className="py-[36px]" aria-labelledby="sitemapArticles">
        <div className="flex items-center justify-between mb-[20px]">
          <div>
            <Eyebrow>All articles</Eyebrow>
            <h2 id="sitemapArticles" className="text-xl sm:text-2xl font-bold text-ink">
              全部文章索引
            </h2>
          </div>
          <span className="text-xs text-ink-tertiary">按发布时间倒序排列</span>
        </div>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-x-8 divide-y divide-border-subtle">
          {articles.map(article => (
            <div key={article.id} className="py-2.5 flex items-center justify-between gap-4 text-sm">
              <Link
                to={`/articles/${article.slug}`}
                className="text-ink hover:text-accent transition-colors truncate"
              >
                {article.title}
              </Link>
              <span className="text-2xs text-ink-tertiary tabular-nums shrink-0">
                {article.time}
              </span>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
};
