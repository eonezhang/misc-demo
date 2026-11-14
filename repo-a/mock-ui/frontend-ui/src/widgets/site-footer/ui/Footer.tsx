import React from 'react';
import type { PublicSiteConfig } from '../../../entities/site';

interface FooterProps {
  config: PublicSiteConfig;
}

export const Footer: React.FC<FooterProps> = React.memo(({ config }) => {
  const currentYear = new Date().getFullYear();
  const siteName = config.siteName || '内容管理平台';
  const footerText = config.footerText || `© ${currentYear} ${siteName}`;
  const { icpNumber, contactEmail, tagline } = config;

  return (
    <footer className="mt-24 border-t border-line bg-surface">
      <div className="max-w-[1440px] mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="flex flex-col md:flex-row md:items-start justify-between gap-8">
          <div className="max-w-sm">
            <p className="font-serif text-lg font-semibold text-fg">{siteName}</p>
            {tagline ? <p className="mt-2 text-sm text-fg-2 leading-relaxed">{tagline}</p> : null}
          </div>

          {contactEmail || icpNumber ? (
            <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
              {contactEmail ? (
                <>
                  <dt className="text-fg-3">联系邮箱</dt>
                  <dd>
                    <a href={`mailto:${contactEmail}`} className="text-fg-2 hover:text-accent-ink transition-colors duration-150">
                      {contactEmail}
                    </a>
                  </dd>
                </>
              ) : null}
              {icpNumber ? (
                <>
                  <dt className="text-fg-3">备案号</dt>
                  <dd className="text-fg-2">{icpNumber}</dd>
                </>
              ) : null}
            </dl>
          ) : null}
        </div>

        <div className="mt-12 pt-6 border-t border-line flex flex-col sm:flex-row justify-between gap-2 text-meta text-fg-3">
          <p>{footerText}</p>
          <p>由 TripCRM CMS 驱动</p>
        </div>
      </div>
    </footer>
  );
});
