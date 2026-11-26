import Link from "next/link";

import { Eyebrow } from "@/components/ui/Eyebrow";
import { articlePath } from "@/lib/format";
import type { HomepageFeedArticle } from "@/lib/homepage";

type HomeSidebarProps = {
  articles: HomepageFeedArticle[];
  siteName: string | null;
};

export function HomeSidebar({ articles, siteName }: HomeSidebarProps) {
  return (
    <aside className="grid grid-cols-1 gap-[var(--spacing-16)] select-none sm:grid-cols-2 md:grid-cols-3 lg:sticky lg:top-[calc(var(--spacing)*96)] lg:grid-cols-1">
      <div className="rounded-xl border border-transparent bg-aux-pink p-[calc(var(--spacing)*22)] text-ink">
        <Eyebrow className="text-aux-pink-ink">Join {siteName ?? "知间"}</Eyebrow>
        <h3 className="mb-[var(--spacing-12)] text-[calc(var(--spacing)*17)] font-bold text-aux-pink-ink">
          收藏值得回看的内容
        </h3>
        <p className="mb-[var(--spacing-16)] text-md leading-relaxed text-ink-secondary">
          从栏目开始探索，先把喜欢的文章留在今天的阅读清单里。
        </p>
        <Link
          href="#topics"
          className="inline-flex min-h-[var(--button-height-sm)] items-center justify-center rounded-[var(--button-radius)] bg-accent px-[var(--button-padding-x-sm)] text-sm font-bold text-on-accent shadow-accent transition-colors hover:bg-accent-hover"
        >
          浏览栏目
        </Link>
      </div>

      <div className="rounded-xl border border-border-subtle bg-surface p-[calc(var(--spacing)*22)]">
        <h3 className="mb-[var(--spacing-14)] text-[calc(var(--spacing)*17)] font-bold text-ink">
          近期更新
        </h3>
        <ol className="m-0 grid list-none gap-[var(--spacing-14)] p-0">
          {articles.slice(0, 3).map((article, index) => (
            <li
              key={article.slug}
              className="grid grid-cols-[calc(var(--spacing)*25)_1fr] items-start gap-[var(--spacing-8)] text-md"
            >
              <span className="font-display text-accent tabular-nums">
                {String(index + 1).padStart(2, "0")}
              </span>
              <Link href={articlePath(article.slug)} className="leading-normal text-ink transition-colors hover:text-accent">
                {article.title}
              </Link>
            </li>
          ))}
        </ol>
      </div>

      <div className="rounded-xl border border-transparent bg-aux-mint p-[calc(var(--spacing)*22)] text-ink sm:col-span-2 md:col-span-1">
        <h3 className="mb-[var(--spacing-12)] text-[calc(var(--spacing)*17)] font-bold text-ink">
          阅读提示
        </h3>
        <p className="text-md leading-relaxed text-ink-secondary">
          在“图文”和“纯文字”之间切换，筛选、排序与分页位置会保留。
        </p>
      </div>
    </aside>
  );
}
