import React from 'react';
import { Link } from 'react-router-dom';
import type { NavItem, NavSection } from '../model/navigation';

interface AdminSidebarViewProps {
  open: boolean;
  sections: NavSection[];
  isActive: (item: NavItem) => boolean;
}

export const AdminSidebarView: React.FC<AdminSidebarViewProps> = ({ open, sections, isActive }) => (
  <aside
    className={`bg-white border-r border-[#e2e8df] w-56 flex-shrink-0 flex flex-col justify-between p-4 py-6 transition-all z-30 ${
      open ? 'block' : 'hidden lg:block'
    }`}
  >
    <div className="space-y-6">
      {sections.map(section => (
        <div
          key={section.title}
          className={`space-y-1 ${section.tone === 'platform' ? 'pt-2 border-t border-[#edf2eb]' : ''}`}
        >
          <div
            className={`px-3 text-[11px] font-bold tracking-wider uppercase mb-2 ${
              section.tone === 'platform' ? 'text-terracotta' : 'text-[#8da090]'
            }`}
          >
            {section.title}
          </div>
          {section.items.map(item => (
            <Link
              key={item.to}
              to={item.to}
              className={`flex items-center gap-2.5 px-3 py-2 rounded-xl text-xs font-semibold transition-colors ${
                isActive(item) ? 'bg-forest text-white' : 'text-[#4f6353] hover:bg-forest-soft'
              }`}
            >
              <item.icon className="w-4 h-4" />
              <span>{item.label}</span>
            </Link>
          ))}
        </div>
      ))}
    </div>

    <div className="p-3 bg-[#f2f6ee] rounded-xl text-[11px] text-[#697d6c]">
      <p className="font-semibold text-forest-dark mb-1">用心记录每一天</p>
      <p>基于领域驱动设计架构构建的高效内容工作室。</p>
    </div>
  </aside>
);
