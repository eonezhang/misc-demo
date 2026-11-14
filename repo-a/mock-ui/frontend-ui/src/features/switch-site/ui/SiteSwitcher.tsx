import React, { useState } from 'react';
import { Check, ChevronDown } from 'lucide-react';
import { useSiteCode } from '../../../entities/site';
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
      className="relative shrink-0 z-50"
      onMouseEnter={() => setOpen(true)}
      onMouseLeave={() => setOpen(false)}
    >
      <button
        type="button"
        onClick={() => setOpen(o => !o)}
        aria-expanded={open}
        aria-haspopup="true"
        className="inline-flex items-center gap-2 h-7 px-2 rounded-md text-meta text-fg-2 hover:text-fg hover:bg-raised transition-colors duration-150 cursor-pointer"
      >
        <span className="text-fg-3">站点</span>
        <span className="text-fg">{currentInfo.name}</span>
        <span className="font-mono text-xs text-fg-3">{currentInfo.code}</span>
        <ChevronDown className="size-4 text-fg-3" strokeWidth={1.5} />
      </button>

      {open && (
        <div className="absolute right-0 top-full pt-2 w-72">
          <div className="rounded-xl bg-surface border border-line shadow-lg shadow-black/5 p-1">
            <p className="px-3 pt-2 pb-1 text-meta text-fg-3">切换站点</p>
            <div className="flex flex-col gap-0.5">
              {PRESET_SITES.map(site => {
                const active = currentSite === site.code;
                return (
                  <button
                    key={site.code}
                    type="button"
                    onClick={() => select(site.code)}
                    className={`w-full text-left px-3 py-2 rounded-lg flex items-center justify-between gap-3 transition-colors duration-150 cursor-pointer ${
                      active ? 'bg-accent-soft' : 'hover:bg-raised'
                    }`}
                  >
                    <span>
                      <span className="block text-sm text-fg">{site.name}</span>
                      <span className="block text-meta text-fg-3">{site.desc}</span>
                    </span>
                    {active && <Check className="size-4 text-accent-ink shrink-0" strokeWidth={1.5} />}
                  </button>
                );
              })}
            </div>

            <form onSubmit={handleCustomSubmit} className="flex gap-2 items-center border-t border-line mt-1 p-2">
              <input
                type="text"
                aria-label="站点标识码"
                placeholder="站点标识码"
                value={customInput}
                onChange={e => setCustomInput(e.target.value)}
                className="flex-1 min-w-0 h-8 px-2 rounded-md bg-raised border border-line text-sm text-fg placeholder:text-fg-3 outline-none focus:border-line-strong"
              />
              <button
                type="submit"
                className="h-8 px-3 rounded-md bg-action text-on-action text-sm font-medium hover:bg-action-hover transition-colors duration-150 cursor-pointer"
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
