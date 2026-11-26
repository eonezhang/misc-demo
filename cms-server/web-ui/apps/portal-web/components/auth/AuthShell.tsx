import Link from "next/link";
import type { ReactNode } from "react";

import { BrandMark } from "@/components/ui/BrandMark";
import { Eyebrow } from "@/components/ui/Eyebrow";

type AuthShellProps = {
  eyebrow: string;
  title: string;
  accentTitle: string;
  description: string;
  benefits: string[];
  children: ReactNode;
};

export function AuthShell({
  eyebrow,
  title,
  accentTitle,
  description,
  benefits,
  children,
}: AuthShellProps) {
  return (
    <section className="grid min-h-[60vh] place-items-center py-[var(--spacing-64)] sm:py-[calc(var(--spacing)*90)]">
      <div className="shell grid grid-cols-1 items-center gap-[calc(var(--spacing)*36)] lg:grid-cols-[1fr_calc(var(--spacing)*460)] lg:gap-[var(--spacing-80)]">
        <div className="mx-auto max-w-[calc(var(--spacing)*500)] text-center lg:mx-0 lg:text-left">
          <Link
            href="/"
            className="mb-[var(--spacing-28)] inline-flex items-center gap-[var(--spacing-10)] font-display text-[calc(var(--spacing)*21)] tracking-tight text-ink select-none lg:mb-[calc(var(--spacing)*52)]"
          >
            <BrandMark size="md" />
            <span>知间</span>
          </Link>
          <Eyebrow>{eyebrow}</Eyebrow>
          <h1 className="mt-0 mb-[var(--spacing-18)] text-[clamp(calc(var(--spacing)*34),4vw,calc(var(--spacing)*52))] leading-[1.18] font-bold tracking-tight text-ink">
            {title}
            <br />
            <span className="text-accent">{accentTitle}</span>
          </h1>
          <p className="m-0 text-base leading-relaxed text-ink-secondary">{description}</p>
          <div className="mt-[var(--spacing-28)] flex flex-wrap justify-center gap-[var(--spacing-10)] select-none lg:justify-start">
            {benefits.map((benefit) => (
              <span
                key={benefit}
                className="rounded-full border border-border-subtle bg-surface px-[var(--spacing-12)] py-[calc(var(--spacing)*7)] text-[calc(var(--spacing)*13)] text-ink-secondary"
              >
                {benefit}
              </span>
            ))}
          </div>
        </div>
        <div className="rounded-[calc(var(--spacing)*18)] border border-border-subtle bg-surface px-[var(--spacing-20)] py-[var(--spacing-24)] shadow-e3 sm:rounded-[calc(var(--spacing)*22)] sm:p-[calc(var(--spacing)*36)]">
          {children}
        </div>
      </div>
    </section>
  );
}
