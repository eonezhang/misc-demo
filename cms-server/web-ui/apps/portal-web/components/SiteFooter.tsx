import Link from "next/link";

import type { PublicSiteConfigResponse } from "../lib/types";
import { BrandMark } from "./ui/BrandMark";

type SiteFooterProps = {
  config: PublicSiteConfigResponse;
};

/**
 * 页脚只展示 SiteConfig 里的真实字段：footerText、icpNumber、contactEmail。
 * 不复制读者 SPA 的关于/联系/协议等链接——那些路由在本应用不存在。
 */
export function SiteFooter({ config }: SiteFooterProps) {
  const siteName = config.values.siteName?.trim() || null;
  const footerText = config.values.footerText?.trim() || null;
  const icpNumber = config.values.icpNumber?.trim() || null;
  const contactEmail = config.values.contactEmail?.trim() || null;

  if (!siteName && !footerText && !icpNumber && !contactEmail) {
    return null;
  }

  return (
    <footer className="border-t border-border-subtle bg-surface">
      <div className="shell flex flex-col gap-[calc(var(--spacing)*16)] py-[calc(var(--spacing)*40)] sm:flex-row sm:items-end sm:justify-between">
        <div className="flex flex-col gap-[calc(var(--spacing)*8)]">
          <Link
            href="/"
            className="inline-flex items-center gap-[calc(var(--spacing)*8)] text-sm font-semibold text-ink transition-colors select-none"
            aria-label={siteName ? siteName + " 首页" : "首页"}
          >
            <BrandMark size="sm" />
            {siteName ? <span>{siteName}</span> : null}
          </Link>
          {footerText ? (
            <p className="max-w-[calc(var(--spacing)*560)] text-xs leading-relaxed text-ink-tertiary">
              {footerText}
            </p>
          ) : null}
        </div>
        {icpNumber || contactEmail ? (
          <div className="flex flex-wrap items-center gap-[var(--spacing-16)] text-xs text-ink-tertiary">
            {icpNumber ? <span>备案号：{icpNumber}</span> : null}
            {contactEmail ? (
              <a href={"mailto:" + contactEmail} className="transition-colors hover:text-accent">
                {contactEmail}
              </a>
            ) : null}
          </div>
        ) : null}
      </div>
    </footer>
  );
}
