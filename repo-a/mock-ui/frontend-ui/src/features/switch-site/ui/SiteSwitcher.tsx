import React, { useState } from 'react';
import { Globe, Check, ChevronDown } from 'lucide-react';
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

  const handleCustomSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (customInput.trim()) {
      onSelectSite(customInput.trim());
      setOpen(false);
      setCustomInput('');
    }
  };

  return (
    <div
      className="relative inline-block text-left text-xs z-50"
      onMouseEnter={() => setOpen(true)}
      onMouseLeave={() => setOpen(false)}
    >
      <button
        type="button"
        onClick={() => setOpen(true)}
        className="flex items-center gap-2 bg-[#f0f3eb] hover:bg-[#e4ebd9] text-forest-deep px-3 py-1.5 rounded-full font-medium transition-colors border border-[#d8e3d3] cursor-pointer"
      >
        <Globe className="w-3.5 h-3.5 text-forest" />
        <span>当前站点: <strong className="font-semibold text-forest-dark">{currentInfo.name}</strong> ({currentInfo.code})</span>
        <ChevronDown className="w-3 h-3 text-muted" />
      </button>

      {open && (
        <div className="absolute right-0 top-full pt-2 w-72 z-50">
          <div className="rounded-xl bg-white shadow-xl border border-forest-light py-2 px-1 focus:outline-none">
            <div className="px-3 py-1.5 text-[11px] font-bold tracking-wider text-[#8da08e] uppercase">
              多站点体验切换
            </div>
            <div className="space-y-1">
              {PRESET_SITES.map(site => (
                <button
                  key={site.code}
                  onClick={() => {
                    onSelectSite(site.code);
                    setOpen(false);
                  }}
                  className={`w-full text-left px-3 py-2 rounded-lg flex items-center justify-between text-xs transition-colors cursor-pointer ${
                    currentSite === site.code ? 'bg-forest-light text-forest-dark font-semibold' : 'hover:bg-forest-soft text-ink'
                  }`}
                >
                  <div>
                    <div className="font-medium text-sm">{site.name}</div>
                    <div className="text-[11px] text-[#718572]">{site.desc}</div>
                  </div>
                  {currentSite === site.code && <Check className="w-4 h-4 text-forest" />}
                </button>
              ))}
            </div>

            <div className="border-t border-[#edf1ea] mt-2 pt-2 px-3">
              <form onSubmit={handleCustomSubmit} className="flex gap-1.5 items-center">
                <input
                  type="text"
                  placeholder="输入站点标识码..."
                  value={customInput}
                  onChange={e => setCustomInput(e.target.value)}
                  className="w-full text-xs px-2.5 py-1.5 rounded-md border border-[#d8e0d4] outline-none focus:border-forest"
                />
                <button
                  type="submit"
                  className="bg-forest text-white px-2.5 py-1.5 rounded-md text-xs font-medium hover:bg-forest-dark cursor-pointer"
                >
                  进入
                </button>
              </form>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
