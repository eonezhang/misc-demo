import React from 'react';
import { Link } from 'react-router-dom';
import type { NavItem, NavSection } from '../model/navigation';

interface AdminSidebarViewProps {
  open: boolean;
  sections: NavSection[];
  isActive: (item: NavItem) => boolean;
}

export const AdminSidebarView: React.FC<AdminSidebarViewProps> = ({ open, sections, isActive }) => (
  <aside className={`bg-surface border-r border-line w-[calc(var(--spacing)*240)] shrink-0 px-[var(--spacing-12)] py-[var(--spacing-16)] ${open ? 'block' : 'hidden lg:block'}`}>
    <nav className="sticky top-[72px] space-y-[var(--spacing-24)]" aria-label="主导航">
      {sections.map(section => (
        <div key={section.title}>
          <div className="px-[var(--spacing-12)] pb-[var(--spacing-8)] text-xs text-fg-3">{section.title}</div>
          <div className="space-y-[var(--spacing-2)]">
            {section.items.map(item => {
              const active = isActive(item);
              return (
                <Link
                  key={item.to}
                  to={item.to}
                  aria-current={active ? 'page' : undefined}
                  className={`flex items-center gap-[var(--spacing-10)] h-[calc(var(--spacing)*36)] px-[var(--spacing-12)] rounded-lg text-sm transition-colors duration-150 ${
                    active ? 'bg-forest-light text-forest-dark font-medium' : 'text-fg-2 hover:bg-raised hover:text-fg'
                  }`}
                >
                  <item.icon className={`w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0 ${active ? 'text-forest' : 'text-fg-3'}`} strokeWidth={1.5} />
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
