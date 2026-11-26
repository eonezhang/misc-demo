import Link from "next/link";

import { BrandMark } from "@/components/ui/BrandMark";
import { moduleHref } from "@/lib/homepage";
import type { NavigationNode, PublicSiteConfigResponse } from "@/lib/types";

const CURRENT_YEAR = new Date().getFullYear();

type SiteFooterProps = {
  config: PublicSiteConfigResponse;
  navigation: NavigationNode[];
};

/** 页脚只使用当前应用真实存在的首页锚点与站点配置字段。 */
export function SiteFooter({ config, navigation }: SiteFooterProps) {
  const siteName = config.values.siteName?.trim() || null;
  const tagline = config.values.tagline?.trim() || "把值得读的内容，留给愿意慢下来的人。";
  const footerText = config.values.footerText?.trim() || null;
  const icpNumber = config.values.icpNumber?.trim() || null;
  const contactEmail = config.values.contactEmail?.trim() || null;

  if (!siteName && !footerText && !icpNumber && !contactEmail && navigation.length === 0) {
    return null;
  }

  return (
    <footer className="border-t border-border-subtle bg-surface">
      <div className="shell py-[calc(var(--spacing)*46)]">
        <div className="grid grid-cols-1 items-start gap-[var(--spacing-32)] lg:grid-cols-[1fr_auto]">
          <div>
            <Link
              href="/"
              className="mb-[var(--spacing-10)] inline-flex items-center gap-[var(--spacing-10)] text-xl font-extrabold tracking-snug text-ink transition-colors select-none"
              aria-label={siteName ? siteName + " 首页" : "首页"}
            >
              <BrandMark size="sm" />
              {siteName ? <span>{siteName}</span> : null}
            </Link>
            <p className="max-w-sm text-sm leading-relaxed text-ink-secondary">{tagline}</p>
          </div>

          <nav
            aria-label="页脚导航"
            className="flex max-w-xl flex-wrap gap-x-[var(--spacing-20)] gap-y-[var(--spacing-10)] text-sm"
          >
            <Link href="/" className="text-ink-secondary transition-colors hover:text-accent">
              首页
            </Link>
            {navigation.map((node) => (
              <Link
                key={node.code}
                href={moduleHref(node.code)}
                className="text-ink-secondary transition-colors hover:text-accent"
              >
                {node.name}
              </Link>
            ))}
          </nav>
        </div>

        <div className="mt-[var(--spacing-28)] flex flex-col items-start justify-between gap-[var(--spacing-8)] border-t border-border-subtle pt-[var(--spacing-20)] text-xs text-ink-tertiary sm:flex-row sm:items-center">
          {footerText ? <p>{footerText}</p> : <p>© {CURRENT_YEAR} {siteName ?? "内容平台"}</p>}
          {icpNumber || contactEmail ? (
            <div className="flex flex-wrap items-center gap-[var(--spacing-16)]">
              {icpNumber ? <span>备案号：{icpNumber}</span> : null}
              {contactEmail ? (
                <a href={"mailto:" + contactEmail} className="transition-colors hover:text-accent">
                  {contactEmail}
                </a>
              ) : null}
            </div>
          ) : null}
        </div>
      </div>
    </footer>
  );
}
