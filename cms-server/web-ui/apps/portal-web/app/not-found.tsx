import Link from "next/link";

/** 中性 404：不读取站点数据，也不暗示任何不存在的站点名称。 */
export default function NotFound() {
  return (
    <main className="shell page-shell text-center">
      <p className="text-xs font-bold tracking-wider text-accent uppercase">404</p>
      <h1 className="mt-[var(--spacing-12)] font-display text-fluid-hero-mobile text-ink sm:text-fluid-hero">
        页面不存在
      </h1>
      <p className="mt-[var(--spacing-16)] text-ink-secondary">
        你访问的站点或页面不存在，或已被移除。
      </p>
      <Link
        href="/"
        className="mt-[calc(var(--spacing)*24)] inline-flex min-h-[var(--button-height-lg)] items-center rounded-[var(--button-radius)] bg-accent px-[var(--button-padding-x-lg)] text-sm font-semibold text-on-accent shadow-accent transition-colors hover:bg-accent-hover"
      >
        返回首页
      </Link>
    </main>
  );
}
