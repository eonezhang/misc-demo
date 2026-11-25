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
      className="max-w-[70ch] rounded-[calc(var(--spacing)*20)] border border-border-subtle bg-surface p-[calc(var(--spacing)*28)] sm:p-[calc(var(--spacing)*36)]"
    >
      <p className="font-semibold text-ink">{title}</p>
      {children ? (
        <p className="mt-[calc(var(--spacing)*10)] leading-relaxed text-ink-secondary">
          {children}
        </p>
      ) : null}
    </aside>
  );
}
