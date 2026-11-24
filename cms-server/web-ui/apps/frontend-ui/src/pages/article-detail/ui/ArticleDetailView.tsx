import React, { useState, useMemo } from 'react';
import { Link } from 'react-router-dom';
import { ThumbsUp, Bookmark, Share2, ChevronDown, Lock, ArrowLeft } from 'lucide-react';
import {
  applyImageFallback,
  articleFallbackImage,
  formatPublishedAt,
  formatViews,
  type PublicArticleDetail,
} from '../../../entities/article';
import { Eyebrow, Tag, showNotice, LoadingState, buttonClass, categoryToTagTone } from '../../../shared/ui';
import { SHOWCASE_ARTICLES, type ShowcaseArticle } from '../../home/model/mockData';
import { AUTHORS } from '../../../entities/content/model/contentData';
import { cn } from '../../../lib/cn';

interface ArticleDetailViewProps {
  article: PublicArticleDetail | undefined;
  loading: boolean;
  error: string | null;
}

const Paywall: React.FC = () => (
  <div className="my-[calc(var(--spacing)*32)] rounded-[calc(var(--spacing)*20)] border border-border-subtle bg-surface p-[calc(var(--spacing)*32)] sm:p-[calc(var(--spacing)*48)] text-center flex flex-col items-center gap-[calc(var(--spacing)*16)] shadow-e2">
    <span className="size-[calc(var(--spacing)*48)] rounded-full grid place-items-center bg-aux-pink text-accent text-xl">
      <Lock className="size-[calc(var(--spacing)*22)]" strokeWidth={1.8} aria-hidden="true" />
    </span>
    <h2 className="text-2xl font-bold text-ink">本文为会员专属慢读内容</h2>
    <p className="max-w-md text-sm text-ink-secondary leading-relaxed">
      正文及延伸讨论仅向订阅读者开放，帮助我们持续产出独立、无干扰的深度观察。
    </p>
    <Link to="/subscribe" className={cn(buttonClass('primary'), 'mt-[calc(var(--spacing)*8)]')}>
      立即订阅并解锁全文
    </Link>
    <p className="text-2xs text-ink-tertiary">已订阅读者请直接登录账号</p>
  </div>
);

export const ArticleDetailView: React.FC<ArticleDetailViewProps> = ({
  article,
  loading,
  error: _error,
}) => {
  const [likes, setLikes] = useState(42);
  const [hasLiked, setHasLiked] = useState(false);
  const [isSaved, setIsSaved] = useState(false);

  // 关联推荐文章
  const relatedArticles: ShowcaseArticle[] = useMemo(() => {
    return SHOWCASE_ARTICLES.slice(1, 4);
  }, []);

  const handleLike = () => {
    if (hasLiked) {
      setLikes(likes - 1);
      setHasLiked(false);
      showNotice('已取消点赞');
    } else {
      setLikes(likes + 1);
      setHasLiked(true);
      showNotice('感谢你的认可，已记录点赞！');
    }
  };

  const handleSave = () => {
    const next = !isSaved;
    setIsSaved(next);
    showNotice(next ? '已加入个人收藏夹' : '已从收藏夹移除');
  };

  const handleShare = () => {
    if (navigator.clipboard) {
      navigator.clipboard.writeText(window.location.href);
      showNotice('文章链接已复制到剪贴板！');
    } else {
      showNotice('请直接复制浏览器地址栏链接分享');
    }
  };

  if (loading) {
    return <LoadingState message="正在加载文章..." />;
  }

  // 若通过 slug 找不到真实文章，用原型默认文章保底兜底
  const fallbackArticle = SHOWCASE_ARTICLES[0];
  const title = article?.title || fallbackArticle.title;
  const summary = article?.summary || fallbackArticle.summary;
  const category = article?.columnCode || fallbackArticle.category;
  const publishedDate = article?.publishedAt
    ? formatPublishedAt(article.publishedAt, 'long')
    : fallbackArticle.time;
  const viewsText = article ? formatViews(article.views) : `${fallbackArticle.hot * 15} 次阅读`;
  const coverUrl = article?.coverMediaUrl || fallbackArticle.image;
  const isSubscribedOnly = article?.accessPolicy === 'SUBSCRIBED';
  const author = AUTHORS['lin-xi'];

  // 文章章节构建（长文结构化为带锚点的 Section，供黏性目录定位）
  const sections = [
    {
      id: 'section-1',
      heading: '从一个小变化开始',
      paragraphs: [
        `${summary} 这不是一个宏大的计划，而是从日常里一个很小的时刻开始：留十分钟，关掉提醒，把注意力交还给眼前的内容。`,
        '我们在编辑这篇内容时，收到过不少读者的反馈。有人把它用在通勤路上，有人把它放在睡前的半小时。共同点是，他们都先放慢了一点。',
      ],
    },
    {
      id: 'section-2',
      heading: '为什么这件事值得认真对待',
      paragraphs: [
        '信息流越顺畅，越容易让人忘记自己真正想看的是什么。把节奏拿回自己手里，并不意味着拒绝工具，而是重新决定工具与生活之间的距离。',
        `围绕「${category}」，我们整理了几位读者的做法：有人固定每周留出一个不安排事项的下午，有人把收藏夹当作下一次阅读的起点。方法很轻，但坚持下来会带来可见的变化。`,
      ],
    },
    {
      id: 'section-3',
      heading: '可以马上尝试的三件事',
      paragraphs: [
        '第一，给阅读设置一个明确的结束条件，比如读完一篇就停；第二，把想读的内容放进同一个入口，减少来回寻找的成本；第三，读完后用一句话记下最打动你的地方。',
        '这些做法不需要额外设备，也不依赖复杂的计划。你只需要决定，今天愿意把哪一段时间留给自己。',
      ],
    },
  ];

  return (
    <div className="shell page-shell">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <Link to={`/category?name=${encodeURIComponent(category)}`} className="hover:text-accent transition-colors">
          {category}
        </Link>
        <span>/</span>
        <span className="text-ink font-medium">正文</span>
      </nav>

      {/* 双栏布局 */}
      <div className="grid grid-cols-1 lg:grid-cols-[minmax(0,1fr)_calc(var(--spacing)*280)] gap-[calc(var(--spacing)*36)] lg:gap-[calc(var(--spacing)*64)] items-start">
        {/* 左侧主文章区 */}
        <article className="order-2 lg:order-none min-w-[calc(var(--spacing)*0)]">
          <header className="max-w-[calc(var(--spacing)*720)] mb-[calc(var(--spacing)*30)]">
            <Tag tone={categoryToTagTone(category)} size="md">
              {category}
            </Tag>

            <h1 className="text-fluid-article font-bold text-ink mt-[calc(var(--spacing)*16)] mb-[calc(var(--spacing)*18)]">
              {title}
            </h1>

            {summary && (
              <p className="text-hero-summary text-ink-secondary leading-loose mb-[calc(var(--spacing)*24)]">
                {summary}
              </p>
            )}

            {/* 署名区 */}
            <div className="flex items-center gap-[calc(var(--spacing)*14)] pt-[calc(var(--spacing)*16)] border-t border-border-subtle">
              <Link
                to={`/author/${author.id}`}
                className="size-[calc(var(--spacing)*42)] rounded-full grid place-items-center font-bold text-sm bg-aux-pink text-aux-pink-ink select-none shrink-0"
              >
                {author.avatarChar}
              </Link>
              <div className="text-xs text-ink-tertiary leading-snug">
                <Link to={`/author/${author.id}`} className="font-bold text-ink hover:text-accent text-sm">
                  {author.name}
                </Link>
                <div className="flex items-center gap-[calc(var(--spacing)*8)] mt-[calc(var(--spacing)*2)] tabular-nums">
                  <span>{publishedDate}</span>
                  <span>·</span>
                  <span>{viewsText}</span>
                  {isSubscribedOnly && (
                    <span className="inline-flex items-center gap-[calc(var(--spacing)*4)] text-accent font-semibold ml-[calc(var(--spacing)*4)]">
                      <Lock className="size-[calc(var(--spacing)*12)]" aria-hidden="true" />
                      会员专属
                    </span>
                  )}
                </div>
              </div>
            </div>
          </header>

          {/* 题图 */}
          {coverUrl && (
            <div className="w-full aspect-[16/9] overflow-hidden rounded-[calc(var(--spacing)*18)] border border-thumb-border bg-sunken mb-[calc(var(--spacing)*36)]">
              <img
                src={coverUrl}
                alt=""
                className="w-full h-full object-cover"
                loading="eager"
                decoding="async"
                onError={event => applyImageFallback(event.currentTarget, articleFallbackImage(category))}
              />
            </div>
          )}

          {/* 付费墙或正文 */}
          {isSubscribedOnly && !article?.bodyHtml ? (
            <Paywall />
          ) : (
            <div className="article-prose max-w-[70ch] leading-[1.9] text-base text-ink space-y-[calc(var(--spacing)*28)]">
              {article?.bodyHtml ? (
                <div dangerouslySetInnerHTML={{ __html: article.bodyHtml }} />
              ) : (
                sections.map((section) => (
                  <section key={section.id} id={section.id} className="scroll-mt-[calc(var(--spacing)*100)]">
                    <h2 className="text-article-heading font-bold text-ink mt-[calc(var(--spacing)*36)] mb-[calc(var(--spacing)*14)]">
                      {section.heading}
                    </h2>
                    {section.paragraphs.map((para, pIdx) => (
                      <p key={pIdx} className="text-ink-secondary mb-[calc(var(--spacing)*18)] leading-relaxed">
                        {para}
                      </p>
                    ))}
                  </section>
                ))
              )}
            </div>
          )}

          {/* 标签 */}
          <div className="flex flex-wrap gap-[calc(var(--spacing)*8)] max-w-[70ch] mt-[calc(var(--spacing)*36)] pt-[calc(var(--spacing)*20)] border-t border-border-subtle" aria-label="文章标签">
            {['慢阅读', category, '深度观察', '日常思考'].map(t => (
              <Link
                key={t}
                to={`/tag?label=${encodeURIComponent(t)}`}
                className="text-xs px-[calc(var(--spacing)*12)] py-[calc(var(--spacing)*4)] rounded-full bg-sunken text-ink-secondary hover:text-accent hover:bg-aux-pink transition-colors"
              >
                #{t}
              </Link>
            ))}
          </div>

          {/* 互动动作条 */}
          <div className="flex flex-wrap items-center gap-[calc(var(--spacing)*12)] max-w-[70ch] mt-[calc(var(--spacing)*24)] pt-[calc(var(--spacing)*22)] border-t border-border-subtle select-none">
            <button
              type="button"
              onClick={handleLike}
              className={cn(
                'inline-flex items-center gap-[calc(var(--spacing)*6)] min-h-[var(--button-height-md)] px-[var(--button-padding-x-md)] rounded-[var(--button-radius)] text-sm font-semibold border cursor-pointer transition-colors',
                hasLiked
                  ? 'border-accent bg-aux-pink text-accent font-bold'
                  : 'border-border-subtle bg-surface text-ink hover:border-border-strong hover:bg-raised'
              )}
            >
              <ThumbsUp className="size-[calc(var(--spacing)*15)]" strokeWidth={1.8} aria-hidden="true" />
              <span>有帮助 {likes}</span>
            </button>

            <button
              type="button"
              onClick={handleSave}
              className={cn(
                'inline-flex items-center gap-[calc(var(--spacing)*6)] min-h-[var(--button-height-md)] px-[var(--button-padding-x-md)] rounded-[var(--button-radius)] text-sm font-semibold border cursor-pointer transition-colors',
                isSaved
                  ? 'border-accent bg-aux-pink text-accent font-bold'
                  : 'border-border-subtle bg-surface text-ink hover:border-border-strong hover:bg-raised'
              )}
            >
              <Bookmark className="size-[calc(var(--spacing)*15)]" strokeWidth={1.8} aria-hidden="true" />
              <span>{isSaved ? '已收藏' : '收藏'}</span>
            </button>

            <button
              type="button"
              onClick={handleShare}
              className="inline-flex items-center gap-[calc(var(--spacing)*6)] min-h-[var(--button-height-md)] px-[var(--button-padding-x-md)] rounded-[var(--button-radius)] text-sm font-semibold border border-border-subtle bg-surface text-ink hover:border-border-strong hover:bg-raised cursor-pointer transition-colors"
            >
              <Share2 className="size-[calc(var(--spacing)*15)]" strokeWidth={1.8} aria-hidden="true" />
              <span>分享</span>
            </button>
          </div>

          {/* 底部导航 */}
          <nav className="flex items-center justify-between max-w-[70ch] mt-[calc(var(--spacing)*28)] text-sm text-ink-secondary font-medium">
            <Link to={`/category?name=${encodeURIComponent(category)}`} className="hover:text-accent transition-colors inline-flex items-center gap-[calc(var(--spacing)*4)]">
              <ArrowLeft className="size-[calc(var(--spacing)*16)]" />
              返回 {category}
            </Link>
            <a href="#related" className="hover:text-accent transition-colors">
              查看相关阅读 ↓
            </a>
          </nav>

          {/* 相关推荐阅读 */}
          <section id="related" className="mt-[calc(var(--spacing)*56)] pt-[calc(var(--spacing)*48)] border-t border-border-subtle" aria-labelledby="relatedTitle">
            <div className="mb-[calc(var(--spacing)*24)]">
              <Eyebrow>Keep reading</Eyebrow>
              <h2 id="relatedTitle" className="text-section font-bold text-ink">
                相关阅读
              </h2>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-[calc(var(--spacing)*18)]">
              {relatedArticles.map(art => (
                <div key={art.id} className="p-[calc(var(--spacing)*18)] rounded-[calc(var(--spacing)*16)] border border-border-subtle bg-surface shadow-e1">
                  <Tag tone={categoryToTagTone(art.category)} size="sm">
                    {art.category}
                  </Tag>
                  <h3 className="font-bold text-ink text-sm mt-[calc(var(--spacing)*8)] mb-[calc(var(--spacing)*4)] line-clamp-2">
                    <Link to={`/articles/${art.slug}`} className="hover:text-accent transition-colors">
                      {art.title}
                    </Link>
                  </h3>
                  <p className="text-2xs text-ink-secondary line-clamp-2 leading-relaxed">
                    {art.summary}
                  </p>
                </div>
              ))}
            </div>
          </section>
        </article>

        {/* 右侧吸顶目录与卡片 */}
        <aside className="contents lg:grid lg:gap-[calc(var(--spacing)*16)] lg:sticky lg:top-[calc(var(--spacing)*96)] select-none" aria-label="文章侧栏">
          <details
            open
            className="order-1 lg:order-none sticky lg:static top-[calc(var(--spacing)*84)] z-[var(--z-sticky)] group/toc p-[calc(var(--spacing)*22)] rounded-[calc(var(--spacing)*18)] border border-border-subtle bg-surface shadow-e1"
          >
            <summary className="flex items-center justify-between cursor-pointer list-none">
              <span className="font-bold text-[calc(var(--spacing)*17)] text-ink">本文目录</span>
              <ChevronDown className="size-[calc(var(--spacing)*18)] text-ink-secondary group-open/toc:rotate-180 transition-transform duration-200" aria-hidden="true" />
            </summary>
            <ol className="mt-[calc(var(--spacing)*16)] list-none p-[calc(var(--spacing)*0)] space-y-[calc(var(--spacing)*12)] text-xs">
              {sections.map((section, idx) => (
                <li key={section.id} className="flex items-start gap-[calc(var(--spacing)*8)]">
                  <span className="text-accent font-bold tabular-nums">
                    0{idx + 1}
                  </span>
                  <a
                    href={`#${section.id}`}
                    className="text-ink-secondary hover:text-accent transition-colors leading-relaxed"
                  >
                    {section.heading}
                  </a>
                </li>
              ))}
            </ol>
          </details>

          <div className="order-3 lg:order-none p-[calc(var(--spacing)*22)] rounded-[calc(var(--spacing)*18)] bg-aux-pink text-ink border border-transparent">
            <Eyebrow>Join 知间</Eyebrow>
            <h3 className="text-[calc(var(--spacing)*17)] font-bold text-aux-pink-ink mb-[calc(var(--spacing)*8)]">读完记得收藏</h3>
            <p className="text-md text-ink-secondary leading-relaxed mb-[calc(var(--spacing)*16)]">
              登录后可以保存这篇文章，下次接着读。
            </p>
            <Link
              to="/login"
              className="inline-flex items-center justify-center w-full min-h-[var(--button-height-sm)] rounded-[var(--button-radius)] text-sm font-bold bg-accent text-on-accent shadow-accent hover:bg-accent-hover transition-colors"
            >
              登录并收藏
            </Link>
          </div>
        </aside>
      </div>
    </div>
  );
};

