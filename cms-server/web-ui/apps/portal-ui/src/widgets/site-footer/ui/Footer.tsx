import React from 'react';
import { Link } from 'react-router-dom';
import type { PublicSiteConfig } from '../../../entities/site';
import { SiteSwitcher } from '../../../features/switch-site';
import { BrandMark } from '../../../shared/ui';

interface FooterProps {
  config: PublicSiteConfig;
}

export const Footer: React.FC<FooterProps> = React.memo(({ config }) => {
  const currentYear = new Date().getFullYear();
  const siteName = config.siteName || '知间';
  const footerText = config.footerText || `© ${currentYear} ${siteName}内容平台 · 界面设计原型`;
  const { icpNumber, contactEmail, tagline } = config;

  return (
    <footer className="border-t border-border-subtle bg-surface">
      <div className="shell py-[calc(var(--spacing)*46)]">
        <div className="grid grid-cols-1 lg:grid-cols-[1fr_auto] gap-[calc(var(--spacing)*32)] items-start">
          <div>
            <Link
              to="/"
              className="inline-flex items-center gap-[calc(var(--spacing)*10)] text-xl font-extrabold tracking-snug text-ink mb-[calc(var(--spacing)*10)] select-none"
              aria-label={`${siteName} 首页`}
            >
              <BrandMark size="sm" />
              <span>{siteName}</span>
            </Link>
            <p className="text-sm text-ink-secondary max-w-sm leading-relaxed">
              {tagline || '把值得读的内容，留给愿意慢下来的人。'}
            </p>
          </div>

          <div className="flex flex-wrap gap-x-[calc(var(--spacing)*20)] gap-y-[calc(var(--spacing)*10)] max-w-xl text-sm">
            <Link to="/" className="text-ink-secondary hover:text-accent transition-colors">首页</Link>
            <Link to="/columns" className="text-ink-secondary hover:text-accent transition-colors">栏目</Link>
            <Link to="/category" className="text-ink-secondary hover:text-accent transition-colors">分类</Link>
            <Link to="/tag" className="text-ink-secondary hover:text-accent transition-colors">标签</Link>
            <Link to="/archive" className="text-ink-secondary hover:text-accent transition-colors">归档</Link>
            <Link to="/subscribe" className="text-ink-secondary hover:text-accent transition-colors">订阅</Link>
            <Link to="/sitemap" className="text-ink-secondary hover:text-accent transition-colors">站点地图</Link>
            <Link to="/about" className="text-ink-secondary hover:text-accent transition-colors">关于</Link>
            <Link to="/contact" className="text-ink-secondary hover:text-accent transition-colors">联系</Link>
            <Link to="/account" className="text-ink-secondary hover:text-accent transition-colors">我的</Link>
            <Link to="/login" className="text-ink-secondary hover:text-accent transition-colors">登录</Link>
            <Link to="/register" className="text-ink-secondary hover:text-accent transition-colors">注册</Link>
            <Link to="/legal?doc=terms" className="text-ink-secondary hover:text-accent transition-colors">用户协议</Link>
            <Link to="/legal?doc=privacy" className="text-ink-secondary hover:text-accent transition-colors">隐私政策</Link>
          </div>
        </div>

        <div className="mt-[calc(var(--spacing)*28)] pt-[calc(var(--spacing)*20)] border-t border-border-subtle flex flex-col sm:flex-row justify-between items-start sm:items-center gap-[calc(var(--spacing)*8)] text-xs text-ink-tertiary">
          <p>{footerText}</p>
          <div className="flex flex-wrap items-center gap-[var(--spacing-16)]">
            <div className="hidden md:block"><SiteSwitcher /></div>
            {icpNumber ? <span>备案号：{icpNumber}</span> : null}
            {contactEmail ? (
              <a href={`mailto:${contactEmail}`} className="hover:text-accent transition-colors">
                {contactEmail}
              </a>
            ) : null}
          </div>
        </div>
      </div>
    </footer>
  );
});

