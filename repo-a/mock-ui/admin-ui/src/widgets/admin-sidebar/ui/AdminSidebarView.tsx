import React from 'react';
import { Link } from 'react-router-dom';
import type { NavItem, NavSection } from '../model/navigation';

interface AdminSidebarViewProps {
  open: boolean;
  sections: NavSection[];
  isActive: (item: NavItem) => boolean;
}

export const AdminSidebarView: React.FC<AdminSidebarViewProps> = ({ open, sections, isActive }) => (
  <aside className={`bg-surface border-r border-line w-60 shrink-0 px-3 py-4 ${open ? 'block' : 'hidden lg:block'}`}>
    <nav className="sticky top-[72px] space-y-6" aria-label="主导航">
      {sections.map(section => (
        <div key={section.title}>
          <div className="px-3 pb-2 text-xs text-fg-3">{section.title}</div>
          <div className="space-y-0.5">
            {section.items.map(item => {
              const active = isActive(item);
              return (
                <Link
                  key={item.to}
                  to={item.to}
                  aria-current={active ? 'page' : undefined}
                  className={`flex items-center gap-2.5 h-9 px-3 rounded-lg text-sm transition-colors duration-150 ${
                    active ? 'bg-forest-light text-forest-dark font-medium' : 'text-fg-2 hover:bg-raised hover:text-fg'
                  }`}
                >
                  <item.icon className={`w-4 h-4 shrink-0 ${active ? 'text-forest' : 'text-fg-3'}`} strokeWidth={1.5} />
                  <span className="truncate">{item.label}</span>
                </Link>
              );
            })}
          </div>
        </div>
      ))}
    </nav>
  </aside>
);
