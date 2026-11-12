import React from 'react';
import type { PublicSiteConfig } from '../../../entities/site';
import { Mail, ShieldCheck } from 'lucide-react';

interface FooterProps {
  config: PublicSiteConfig;
}

export const Footer: React.FC<FooterProps> = React.memo(({ config }) => {
  const currentYear = new Date().getFullYear();
  const siteName = config.siteName || '内容管理平台';
  const footerText = config.footerText || `© ${currentYear} ${siteName} · 珍惜生活中的每一刻`;
  const icpNumber = config.icpNumber;
  const contactEmail = config.contactEmail;

  return (
    <footer className="border-t border-[#e2e8dc] bg-[#f0f4ec] mt-24 py-14 text-xs text-[#6e8271]">
      <div className="max-w-[1500px] mx-auto px-4 sm:px-6 lg:px-10">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-8 pb-10 border-b border-[#e1e9db]">
          {/* 品牌愿景 */}
          <div className="space-y-3">
            <div className="flex items-center gap-2 text-ink font-serif font-bold text-xl">
              <span className="text-[#678e5f]">✳</span>
              <span>{siteName}</span>
            </div>
            <p className="text-xs text-[#768a78] leading-relaxed max-w-sm">
              {config.tagline || '管理一个站点的站点配置与内容，向外部消费者提供只读的站点前台数据。'}
            </p>
          </div>

          {/* 站点信息 */}
          <div className="space-y-2 text-xs">
            <h4 className="font-semibold text-ink text-sm mb-3">关于与联系</h4>
            {contactEmail && (
              <div className="flex items-center gap-2 text-[#657a68]">
                <Mail className="w-3.5 h-3.5 text-forest" />
                <span>联系邮箱: <a href={`mailto:${contactEmail}`} className="underline hover:text-forest">{contactEmail}</a></span>
              </div>
            )}
            {icpNumber && (
              <div className="flex items-center gap-2 text-[#657a68]">
                <ShieldCheck className="w-3.5 h-3.5 text-forest" />
                <span>备案号: {icpNumber}</span>
              </div>
            )}
          </div>

          {/* 系统标语 */}
          <div className="space-y-2 text-xs md:text-right">
            <div className="inline-block p-3 rounded-xl bg-white border border-[#e2ebd9] text-left">
              <p className="font-semibold text-forest-dark text-xs mb-1">TripCRM Headless CMS</p>
              <p className="text-[11px] text-[#788e7a]">多站点内容治理 · 领域驱动设计架构</p>
            </div>
          </div>
        </div>

        {/* 底部版权 */}
        <div className="pt-8 flex flex-col sm:flex-row justify-between items-center gap-4 text-[11px] text-[#869988]">
          <p>{footerText}</p>
          <p className="flex items-center gap-2">
            <span>Powered by TripCRM CMS Engine</span>
            <span>·</span>
            <span className="font-mono">Visitor Sessionless</span>
          </p>
        </div>
      </div>
    </footer>
  );
});
