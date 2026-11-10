import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { publicApi } from '../api/client';
import { PublicHomepage, PublicArticleSummary } from '../api/types';
import { useSite } from '../components/SiteLayout';
import { ArticleCard } from '../components/ArticleCard';
import { ArrowRight, Sparkles, BookOpen, Clock } from 'lucide-react';

export const HomePage: React.FC = () => {
  const { siteCode, config } = useSite();
  const [homepage, setHomepage] = useState<PublicHomepage | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    setLoading(true);

    publicApi
      .getHomepage(siteCode)
      .then(res => {
        if (active) {
          setHomepage(res);
          setLoading(false);
        }
      })
      .catch(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [siteCode]);

  if (loading) {
    return (
      <div className="py-24 text-center">
        <div className="inline-block w-8 h-8 border-3 border-forest border-t-transparent rounded-full animate-spin mb-4" />
        <p className="text-xs text-[#7d9180] font-serif">正在编排杂志首页...</p>
      </div>
    );
  }

  if (!homepage || homepage.modules.length === 0) {
    return (
      <div className="py-20 text-center bg-white rounded-2xl border border-[#e4ebd0] p-12 max-w-xl mx-auto shadow-sm">
        <span className="text-4xl text-forest/40 font-serif block mb-3">✳</span>
        <h2 className="font-serif text-2xl font-bold text-ink mb-2">欢迎来到 {config.siteName || siteCode}</h2>
        <p className="text-xs text-[#6e8571] mb-6">该站点尚未在后台编排首页版式。您可以浏览全部文章库。</p>
        <Link
          to="/articles"
          className="inline-flex items-center gap-2 bg-forest text-white px-5 py-2.5 rounded-full text-xs font-semibold hover:bg-forest-dark transition-colors"
        >
          <span>浏览文章库</span>
          <ArrowRight className="w-3.5 h-3.5" />
        </Link>
      </div>
    );
  }

  return (
    <div className="space-y-16 sm:space-y-24">
      {homepage.modules.map((module, idx) => {
        if (module.articles.length === 0) return null;

        // 1. FEATURED 精选模块
        if (module.type === 'FEATURED') {
          const bannerArticle = module.articles.find(a => a.id === module.bannerArticleId) || module.articles[0];
          const otherArticles = module.articles.filter(a => a !== bannerArticle);

          return (
            <section key={idx} className="space-y-8">
              {/* 大图杂志封面 Banner */}
              {bannerArticle && (
                <div className="relative rounded-2xl overflow-hidden border border-[#d8e3d2] shadow-sm bg-gradient-to-r from-forest-dark to-[#34513d] text-white">
                  <div className="grid grid-cols-1 lg:grid-cols-12 min-h-[420px]">
                    {/* 左侧文案 */}
                    <div className="lg:col-span-7 p-8 sm:p-12 lg:p-16 flex flex-col justify-between z-10">
                      <div>
                        <div className="inline-flex items-center gap-2 text-xs font-semibold text-[#c8e2cb] tracking-wider uppercase mb-4 bg-white/10 px-3 py-1 rounded-full backdrop-blur">
                          <Sparkles className="w-3.5 h-3.5" />
                          <span>特刊精选 · {bannerArticle.columnCode}</span>
                        </div>
                        <Link to={`/articles/${bannerArticle.slug}`} className="block group">
                          <h1 className="font-serif text-3xl sm:text-4xl lg:text-5xl font-bold tracking-tight text-white leading-[1.2] group-hover:text-[#e4f3e6] transition-colors mb-4">
                            {bannerArticle.title}
                          </h1>
                        </Link>
                        <p className="text-sm sm:text-base text-white/85 line-clamp-3 leading-relaxed max-w-xl font-sans">
                          {bannerArticle.summary}
                        </p>
                      </div>

                      <div className="pt-8 flex items-center justify-between">
                        <Link
                          to={`/articles/${bannerArticle.slug}`}
                          className="inline-flex items-center gap-2 bg-white text-forest-dark px-6 py-3 rounded-full text-xs sm:text-sm font-bold hover:bg-[#eff7f0] transition-colors shadow"
                        >
                          <span>阅读特刊全文</span>
                          <ArrowRight className="w-4 h-4" />
                        </Link>
                        <div className="text-xs text-white/60 flex items-center gap-3">
                          <span className="flex items-center gap-1">
                            <Clock className="w-3.5 h-3.5" /> 深度阅读
                          </span>
                        </div>
                      </div>
                    </div>

                    {/* 右侧配图 */}
                    <div className="lg:col-span-5 relative min-h-[260px] lg:min-h-full">
                      {bannerArticle.coverMediaUrl ? (
                        <img
                          src={bannerArticle.coverMediaUrl}
                          alt={bannerArticle.title}
                          className="w-full h-full object-cover"
                        />
                      ) : (
                        <div className="w-full h-full flex items-center justify-center bg-forest/30">
                          <span className="text-6xl text-white/30 font-serif">✳</span>
                        </div>
                      )}
                      <div className="absolute inset-0 bg-gradient-to-t lg:bg-gradient-to-r from-forest-dark/90 via-transparent to-transparent" />
                    </div>
                  </div>
                </div>
              )}

              {/* 其余精选文章 */}
              {otherArticles.length > 0 && (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                  {otherArticles.map(art => (
                    <ArticleCard key={art.slug} article={art} />
                  ))}
                </div>
              )}
            </section>
          );
        }

        // 2. LATEST 最新文章模块
        if (module.type === 'LATEST') {
          return (
            <section key={idx} className="space-y-6">
              <div className="flex items-end justify-between border-b border-[#e2ebd9] pb-4">
                <div>
                  <p className="text-[11px] font-bold text-terracotta tracking-widest uppercase mb-1">
                    Recently Published
                  </p>
                  <h2 className="font-serif text-2xl sm:text-3xl font-bold text-ink flex items-center gap-2">
                    <BookOpen className="w-6 h-6 text-forest" />
                    <span>最新上线内容</span>
                  </h2>
                </div>
                <Link
                  to="/articles"
                  className="text-xs font-semibold text-forest hover:text-forest-dark flex items-center gap-1 border-b border-forest/40 pb-0.5"
                >
                  <span>查看全部文章 ↗</span>
                </Link>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
                {module.articles.map((art: PublicArticleSummary) => (
                  <ArticleCard key={art.slug} article={art} />
                ))}
              </div>
            </section>
          );
        }

        // 3. COLUMN 栏目专题模块
        if (module.type === 'COLUMN') {
          return (
            <section key={idx} className="space-y-6 bg-white/70 p-6 sm:p-8 rounded-2xl border border-[#e5ece0]">
              <div className="flex items-end justify-between border-b border-[#e9eee6] pb-4">
                <div>
                  <p className="text-[11px] font-bold text-forest tracking-widest uppercase mb-1">
                    Column Feature
                  </p>
                  <h2 className="font-serif text-2xl font-bold text-ink">
                    栏目专题：{module.columnCode}
                  </h2>
                </div>
                {module.columnCode && (
                  <Link
                    to={`/articles?column=${encodeURIComponent(module.columnCode)}`}
                    className="text-xs font-semibold text-terracotta hover:underline"
                  >
                    更多本栏目内容 ↗
                  </Link>
                )}
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {module.articles.map((art: PublicArticleSummary) => (
                  <ArticleCard key={art.slug} article={art} variant="list" />
                ))}
              </div>
            </section>
          );
        }

        return null;
      })}
    </div>
  );
};
