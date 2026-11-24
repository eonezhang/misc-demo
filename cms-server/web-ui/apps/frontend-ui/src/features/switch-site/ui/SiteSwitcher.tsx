import React, { useState } from 'react';
import { Check, ChevronDown } from 'lucide-react';
import { useSiteCode } from '../../../entities/site';
import { cn } from '../../../lib/cn';
import { useSwitchSite } from '../model/useSwitchSite';

interface SiteSwitcherViewProps {
  currentSite: string;
  onSelectSite: (siteCode: string) => void;
}

const PRESET_SITES = [
  { code: 'huatian', name: '花田日和', desc: '人文生活与园艺杂刊' },
  { code: 'demo-news', name: '城市观察', desc: '每日给你一座城市的切面' },
  { code: 'demo-travel', name: '慢行地图', desc: '把路线写下来，再慢慢走' },
];

export const SiteSwitcher: React.FC = () => {
  const siteCode = useSiteCode();
  const switchSite = useSwitchSite();
  return <SiteSwitcherView currentSite={siteCode} onSelectSite={switchSite} />;
};

const SiteSwitcherView: React.FC<SiteSwitcherViewProps> = ({ currentSite, onSelectSite }) => {
  const [open, setOpen] = useState(false);
  const [customInput, setCustomInput] = useState('');

  const currentInfo = PRESET_SITES.find(s => s.code === currentSite) || {
    code: currentSite,
    name: currentSite,
    desc: '自定义站点',
  };

  const select = (code: string) => {
    onSelectSite(code);
    setOpen(false);
  };

  const handleCustomSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (customInput.trim()) {
      select(customInput.trim());
      setCustomInput('');
    }
  };

  return (
    <div
      className="relative shrink-0 z-[var(--z-dropdown)]"
      onMouseEnter={() => setOpen(true)}
      onMouseLeave={() => setOpen(false)}
    >
      <button
        type="button"
        onClick={() => setOpen(o => !o)}
        aria-expanded={open}
        aria-haspopup="true"
        className="inline-flex items-center gap-[var(--spacing-8)] min-h-[var(--button-height-sm)] px-[var(--button-padding-x-sm)] rounded-[var(--button-radius)] text-sm text-ink-secondary hover:text-ink hover:bg-raised transition-colors duration-fast cursor-pointer"
      >
        <span className="hidden sm:inline text-ink-tertiary">站点</span>
        <span className="text-ink">{currentInfo.name}</span>
        <span className="hidden xl:inline font-mono text-xs text-ink-tertiary">{currentInfo.code}</span>
        <ChevronDown className="size-[var(--icon-size-xs)] text-ink-tertiary" strokeWidth={1.5} aria-hidden="true" />
      </button>

      {open && (
        <div className="absolute right-[calc(var(--spacing)*0)] top-full pt-[var(--spacing-10)] w-[calc(var(--spacing)*288)]">
          <div className="rounded-xl bg-surface border border-border-subtle shadow-e3 p-[var(--spacing-6)]">
            <p className="px-[var(--spacing-12)] pt-[var(--spacing-8)] pb-[var(--spacing-4)] text-xs text-ink-tertiary">切换站点</p>
            <div className="flex flex-col gap-[calc(var(--spacing)*2)]">
              {PRESET_SITES.map(site => {
                const active = currentSite === site.code;
                return (
                  <button
                    key={site.code}
                    type="button"
                    onClick={() => select(site.code)}
                    className={cn(
                      'w-full text-left px-[var(--spacing-12)] py-[var(--spacing-8)] rounded-lg flex items-center justify-between gap-[var(--spacing-12)] transition-colors duration-fast cursor-pointer hover:bg-raised',
                      active && 'bg-accent-subtle'
                    )}
                  >
                    <span>
                      <span className="block text-sm text-ink">{site.name}</span>
                      <span className="block text-xs text-ink-tertiary">{site.desc}</span>
                    </span>
                    {active && <Check className="size-[var(--icon-size-xs)] text-accent shrink-0" strokeWidth={1.5} aria-hidden="true" />}
                  </button>
                );
              })}
            </div>

            <form onSubmit={handleCustomSubmit} className="flex gap-[var(--spacing-8)] items-center border-t border-border-subtle mt-[var(--spacing-4)] p-[var(--spacing-8)]">
              <input
                type="text"
                aria-label="站点标识码"
                placeholder="站点标识码"
                value={customInput}
                onChange={e => setCustomInput(e.target.value)}
                className="flex-1 min-w-[calc(var(--spacing)*0)] h-[var(--input-height-sm)] px-[var(--input-padding-x)] rounded-[var(--button-radius)] bg-input border border-border-input text-sm text-ink placeholder:text-ink-placeholder focus:border-border-focus"
              />
              <button
                type="submit"
                className="h-[var(--input-height-sm)] px-[var(--spacing-12)] rounded-[var(--button-radius)] bg-accent text-on-accent text-sm font-semibold hover:bg-accent-hover transition-colors duration-fast cursor-pointer"
              >
                进入
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
