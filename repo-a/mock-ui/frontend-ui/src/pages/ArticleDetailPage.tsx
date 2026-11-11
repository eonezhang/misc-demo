import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { publicApi } from '../api/client';
import { PublicArticleDetail } from '../api/types';
import { useSite } from '../components/SiteLayout';
import { ArrowLeft, Eye, Lock, ShieldAlert, Sparkles } from 'lucide-react';

const dateFormatter = new Intl.DateTimeFormat('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
});

export const ArticleDetailPage: React.FC = () => {
  const { siteCode, config } = useSite();
  const { slug } = useParams<{ slug: string }>();

  const [article, setArticle] = useState<PublicArticleDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // 1. 数据请求 Effect：仅随 siteCode 和 slug 变化，不受 config.siteName 异步到达干扰
  useEffect(() => {
    if (!slug) {
      setLoading(false);
      setError('未指定文章标识');
      return;
    }

    let active = true;
    setLoading(true);
    setError(null);

    publicApi
      .getArticleDetail(siteCode, slug)
      .then(res => {
        if (!active) return;
        setArticle(res);
        setLoading(false);
      })
      .catch(err => {
        if (!active) return;
        setError(err.message || '文章不存在或已被撤回');
        setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [siteCode, slug]);

  // 2. 标题同步 Effect：拆分独立，并在组件卸载时恢复原网页标题
  useEffect(() => {
    if (!article) return;
    const originalTitle = document.title;
    if (article.effectiveSeo?.title) {
      document.title = article.effectiveSeo.title;
    } else {
      document.title = `${article.title} — ${config.siteName || siteCode}`;
    }
    return () => {
      document.title = originalTitle;
    };
  }, [article, config.siteName, siteCode]);

  if (loading) {
    return (
      <div className="py-24 text-center">
        <div className="inline-block w-8 h-8 border-3 border-forest border-t-transparent rounded-full animate-spin mb-3" />
        <p className="text-xs text-[#7d9180] font-serif">正在翻开这篇故事...</p>
      </div>
    );
  }

  if (error || !article) {
    return (
      <div className="py-20 text-center bg-white rounded-2xl border border-[#e5ebe0] max-w-lg mx-auto p-10">
        <ShieldAlert className="w-12 h-12 text-terracotta mx-auto mb-3" />
        <h2 className="font-serif text-2xl font-bold text-ink mb-2">未找到该文章</h2>
        <p className="text-xs text-[#6e8271] mb-6">
          {error || '该内容可能未上线、已被撤回或永久链接（slug）发生了变更。'}
        </p>
        <Link
          to="/articles"
          className="inline-flex items-center gap-1.5 bg-forest text-white px-5 py-2.5 rounded-full text-xs font-semibold hover:bg-forest-dark"
        >
          <ArrowLeft className="w-3.5 h-3.5" /> 返回文章库
        </Link>
      </div>
    );
  }

  const isSubscribedOnly = article.accessPolicy === 'SUBSCRIBED';
  const hasFullContent = Boolean(article.bodyHtml);
  const formattedDate = article.publishedAt
    ? dateFormatter.format(new Date(article.publishedAt))
    : '';

  return (
    <article className="max-w-[880px] mx-auto space-y-10">
      {/* 顶部面包屑 */}
      <nav className="flex items-center gap-2 text-xs text-[#8da08e]">
        <Link to="/" className="hover:text-forest">首页</Link>
        <span>/</span>
        <Link to="/articles" className="hover:text-forest">全部文章</Link>
        <span>/</span>
        <Link to={`/articles?column=${encodeURIComponent(article.columnCode)}`} className="text-terracotta font-medium hover:underline">
          {article.columnCode}
        </Link>
      </nav>

      {/* 文章头信息 */}
      <header className="space-y-5 border-b border-[#e1e9db] pb-8">
        <div className="flex items-center gap-3 flex-wrap">
          <span className="text-xs font-bold text-terracotta tracking-wider uppercase bg-[#fdf2ec] px-3 py-1 rounded-full border border-[#f5ded2]">
            {article.columnCode}
          </span>
          {isSubscribedOnly && (
            <span className="inline-flex items-center gap-1 text-xs font-bold bg-[#faf3ea] text-terracotta px-3 py-1 rounded-full border border-[#f3ddd0]">
              <Lock className="w-3.5 h-3.5" /> 订阅专享
            </span>
          )}
          <span className="text-xs text-[#899c8b]">{formattedDate}</span>
          <span className="text-xs text-[#899c8b] ml-auto flex items-center gap-1">
            <Eye className="w-3.5 h-3.5" /> 阅读 {article.views} 次
          </span>
        </div>

        <h1 className="font-serif text-3xl sm:text-4xl lg:text-5xl font-bold tracking-tight text-ink leading-[1.25]">
          {article.title}
        </h1>

        {/* 标签 */}
        {article.tags.length > 0 && (
          <div className="flex items-center gap-2 flex-wrap pt-2">
            {article.tags.map(tag => (
              <Link
                key={tag.id}
                to={`/articles?tag=${encodeURIComponent(tag.name)}`}
                className="text-xs bg-forest-soft hover:bg-forest-light text-[#4a6b50] px-3 py-1 rounded-full transition-colors"
              >
                #{tag.name}
              </Link>
            ))}
          </div>
        )}
      </header>

      {/* 封面图 */}
      {article.coverMediaUrl && (
        <div className="rounded-2xl overflow-hidden aspect-[16/9] shadow-md bg-forest-soft">
          <img
            src={article.coverMediaUrl}
            alt={article.title}
            fetchPriority="high"
            decoding="async"
            className="w-full h-full object-cover"
          />
        </div>
      )}

      {/* 摘要导读卡片（公开透明可见） */}
      {article.summary && (
        <div className="bg-[#f2f6ee] border-l-4 border-forest p-6 rounded-r-2xl text-ink font-serif italic text-base sm:text-lg leading-relaxed shadow-sm">
          <p className="text-[11px] font-sans font-bold text-forest tracking-wider uppercase mb-1 not-italic">
            导语 / Summary
          </p>
          <p className="text-[#364e3c]">{article.summary}</p>
        </div>
      )}

      {/* 正文区域 */}
      {hasFullContent ? (
        <div
          className="article-prose pt-4"
          dangerouslySetInnerHTML={{ __html: article.bodyHtml! }}
        />
      ) : (
        /* 受保护订阅文章：正文遮蔽与订阅引导墙 (Paywall) */
        <div className="mt-8 relative rounded-2xl border border-[#e5d4cb] bg-linear-to-b from-[#faf6f3] to-[#fbf0ea] p-8 sm:p-12 text-center shadow-lg space-y-6 overflow-hidden">
          <div className="inline-flex items-center justify-center w-14 h-14 rounded-full bg-terracotta text-white shadow-md mx-auto">
            <Lock className="w-6 h-6" />
          </div>

          <div className="max-w-md mx-auto space-y-2">
            <h3 className="font-serif text-2xl font-bold text-ink">
              本文为读者订阅专享深度内容
            </h3>
            <p className="text-xs sm:text-sm text-[#7d6c63] leading-relaxed">
              本文已被设定为受保护内容（SUBSCRIBED）。根据系统访问策略与可见性规则，正文未向公共访客下发。
            </p>
          </div>

          <div className="p-4 rounded-xl bg-white/80 border border-[#eddcd4] max-w-sm mx-auto text-xs text-[#897368] space-y-2 text-left">
            <div className="flex items-center gap-1.5 font-bold text-ink">
              <Sparkles className="w-4 h-4 text-terracotta" />
              <span>订阅解锁权益：</span>
            </div>
            <ul className="list-disc list-inside space-y-1 pl-1 text-[11px]">
              <li>阅读本篇深度专栏完整图文与参数手册</li>
              <li>解锁高清音视频插播与全库会员特写</li>
              <li>获得最新特刊优先推送通知</li>
            </ul>
          </div>

          <div className="pt-2">
            <button
              type="button"
              onClick={() => alert('当前部署环境尚未开放读者在线付费注册，敬请期待后续专栏开放！')}
              className="bg-forest hover:bg-forest-dark text-white px-8 py-3 rounded-full text-xs font-bold tracking-wide shadow-md transition-all hover:shadow-lg inline-flex items-center gap-2"
            >
              <span>订阅专栏以解锁正文</span>
              <Sparkles className="w-3.5 h-3.5" />
            </button>
            <p className="text-[10px] text-[#9a887e] mt-3">
              已持有订阅授权？请在外部读者系统完成身份凭据核验。
            </p>
          </div>
        </div>
      )}

      {/* 底部返回与导航 */}
      <footer className="pt-12 border-t border-[#e2ebd9] flex items-center justify-between">
        <Link
          to="/articles"
          className="inline-flex items-center gap-2 text-xs font-semibold text-forest hover:text-forest-dark bg-white px-4 py-2.5 rounded-full border border-[#dce5d7] hover:bg-forest-soft transition-colors"
        >
          <ArrowLeft className="w-4 h-4" /> 返回文章列表
        </Link>
        <span className="text-[11px] text-[#8ea08f]">
          永久短链接: <code className="font-mono bg-[#f0f4ec] px-1.5 py-0.5 rounded">/articles/{article.slug}</code>
        </span>
      </footer>
    </article>
  );
};
