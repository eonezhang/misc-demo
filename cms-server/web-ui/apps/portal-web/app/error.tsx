"use client";

type ErrorPageProps = {
  error: Error & { digest?: string };
  reset: () => void;
};

/**
 * 路由级错误边界：非 404 的公开 API 失败会落到这里。
 * 只给出中性提示与重试入口，不展示错误细节、不伪造站点内容。
 */
export default function ErrorPage({ reset }: ErrorPageProps) {
  return (
    <main className="shell page-shell">
      <h1 className="font-display text-fluid-hero-mobile text-ink sm:text-fluid-hero">
        内容暂时无法加载
      </h1>
      <p className="mt-[var(--spacing-12)] max-w-[calc(var(--spacing)*560)] text-ink-secondary">
        页面暂时不可用，请稍后再试。
      </p>
      <button
        type="button"
        onClick={reset}
        className="mt-[var(--spacing-24)] inline-flex h-[var(--button-height-md)] items-center rounded-[var(--radius-lg)] bg-accent px-[var(--spacing-20)] font-semibold text-on-accent transition-colors duration-150 hover:bg-accent-hover"
      >
        重新加载
      </button>
    </main>
  );
}
