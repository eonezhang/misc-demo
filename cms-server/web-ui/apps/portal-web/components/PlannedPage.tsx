import Link from "next/link";

import { Eyebrow } from "@/components/ui/Eyebrow";

type PlannedPageProps = {
  eyebrow: string;
  title: string;
  description: string;
};

export function PlannedPage({ eyebrow, title, description }: PlannedPageProps) {
  return (
    <section className="shell page-shell">
      <div className="mx-auto max-w-[calc(var(--spacing)*680)] py-[var(--spacing-48)] text-center">
        <Eyebrow>{eyebrow}</Eyebrow>
        <h1 className="font-display text-fluid-1 text-ink">{title}</h1>
        <p className="mx-auto mt-[var(--spacing-16)] max-w-[calc(var(--spacing)*520)] text-lg leading-relaxed text-ink-secondary">
          {description}
        </p>
        <Link
          href="/"
          className="mt-[var(--spacing-28)] inline-flex min-h-[var(--button-height-md)] items-center justify-center rounded-[var(--button-radius)] bg-accent px-[var(--button-padding-x-md)] text-sm font-bold text-on-accent shadow-accent transition-colors hover:bg-accent-hover"
        >
          返回首页
        </Link>
      </div>
    </section>
  );
}
