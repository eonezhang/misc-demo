import { Lock } from "lucide-react";
import type { ReactNode } from "react";

type AccessNoticeProps = {
  title: string;
  children?: ReactNode;
};

/**
 * 正文不可见时的中性静态提示。
 *
 * 不是 toast、不提供登录或订阅跳转、不暗示"稍后重试就能看到"：
 * 只解释这里为什么没有正文，内容完全来自后端返回的摘要。
 */
export function AccessNotice({ title, children }: AccessNoticeProps) {
  return (
    <aside
      aria-label="内容访问提示"
      className="my-[var(--spacing-32)] flex max-w-[70ch] flex-col items-center gap-[var(--spacing-16)] rounded-[var(--spacing-20)] border border-border-subtle bg-surface p-[var(--spacing-32)] text-center shadow-e2 sm:p-[var(--spacing-48)]"
    >
      <span className="grid size-[var(--spacing-48)] place-items-center rounded-full bg-aux-pink text-accent">
        <Lock className="size-[calc(var(--spacing)*22)]" strokeWidth={1.8} aria-hidden="true" />
      </span>
      <h2 className="text-2xl font-bold text-ink">{title}</h2>
      {children ? (
        <p className="max-w-md text-sm leading-relaxed text-ink-secondary">{children}</p>
      ) : null}
    </aside>
  );
}
