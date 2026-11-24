import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import type { NavItem, NavSection } from '../model/navigation';

interface AdminSidebarViewProps {
  open: boolean;
  collapsed: boolean;
  sections: NavSection[];
  isActive: (item: NavItem) => boolean;
  onRequestExpand: () => void;
  onNavigate: () => void;
}

const EXPANDED_KEY = 'zhijian-nav-expanded';

function readExpandedState(sections: NavSection[]): Record<string, boolean> {
  try {
    const saved = JSON.parse(localStorage.getItem(EXPANDED_KEY) || '{}') as Record<string, boolean>;
    return Object.fromEntries(sections.map(section => [section.title, saved[section.title] ?? true]));
  } catch {
    return Object.fromEntries(sections.map(section => [section.title, true]));
  }
}

export const AdminSidebarView: React.FC<AdminSidebarViewProps> = ({
  open,
  collapsed,
  sections,
  isActive,
  onRequestExpand,
  onNavigate,
}) => {
  const [expanded, setExpanded] = useState<Record<string, boolean>>(() => readExpandedState(sections));

  useEffect(() => {
    try {
      localStorage.setItem(EXPANDED_KEY, JSON.stringify(expanded));
    } catch {
      // 隐私模式或存储配额异常时仅保留当前会话状态。
    }
  }, [expanded]);

  const toggleSection = (sectionTitle: string) => {
    if (collapsed) {
      onRequestExpand();
      return;
    }
    setExpanded(current => ({ ...current, [sectionTitle]: !current[sectionTitle] }));
  };

  return (
    <aside
      id="adminSidebar"
      data-open={open ? 'true' : 'false'}
      data-collapsed={collapsed ? 'true' : 'false'}
      className="admin-sidebar fixed inset-y-0 left-0 z-sidebar flex h-dvh w-[var(--layout-sidebar-width)] shrink-0 flex-col overflow-y-auto border-r border-border-subtle bg-surface px-[var(--spacing-14)] py-[var(--spacing-16)] shadow-e3 lg:sticky lg:top-0 lg:z-sidebar lg:w-auto lg:shadow-none"
      aria-label="后台主导航"
    >
      <div className="sidebar-brand flex items-center justify-between px-[var(--spacing-8)] pb-[var(--spacing-20)] pt-[var(--spacing-4)]">
        <Link to="/dashboard" className="flex items-center gap-[var(--spacing-10)] text-xl font-bold text-ink" aria-label="知间 CMS">
          <span className="grid size-[var(--spacing-32)] shrink-0 -rotate-3 place-items-center rounded-md bg-accent text-on-accent" aria-hidden="true">
            <span className="flex flex-col gap-[var(--spacing-4)]">
              <span className="block h-[3px] w-[var(--spacing-14)] rounded-pill bg-current" />
              <span className="block h-[3px] w-[var(--spacing-18)] rounded-pill bg-current" />
              <span className="block h-[3px] w-[var(--spacing-10)] rounded-pill bg-current" />
            </span>
          </span>
          <span className="sidebar-wordmark">知间</span>
        </Link>
        <span className="sidebar-badge rounded-xs bg-aux-pink px-[var(--spacing-8)] py-[var(--spacing-2)] text-2xs font-bold text-aux-pink-ink">CMS</span>
      </div>

      <nav className="grid flex-1 content-start gap-[var(--spacing-14)]" aria-label="主导航">
        {sections.map((section, sectionIndex) => {
          const hasActive = section.items.some(isActive);
          const sectionOpen = collapsed || hasActive || expanded[section.title] !== false;
          const SectionIcon = section.items[0]?.icon;
          const groupId = `admin-nav-group-${sectionIndex}`;

          return (
            <div key={section.title}>
              <button
                type="button"
                className={`sidebar-nav-toggle flex min-h-[var(--spacing-32)] w-full items-center gap-[var(--spacing-10)] rounded-md px-[var(--spacing-12)] text-left text-2xs font-bold text-ink-tertiary hover:bg-surface-hover hover:text-ink ${hasActive ? 'text-aux-pink-ink' : ''}`}
                aria-expanded={sectionOpen}
                aria-controls={groupId}
                aria-label={section.title}
                title={collapsed ? section.title : undefined}
                onClick={() => toggleSection(section.title)}
                onKeyDown={event => {
                  if (event.key === 'ArrowRight') {
                    event.preventDefault();
                    setExpanded(current => ({ ...current, [section.title]: true }));
                  }
                  if (event.key === 'ArrowLeft') {
                    event.preventDefault();
                    setExpanded(current => ({ ...current, [section.title]: false }));
                  }
                }}
              >
                {SectionIcon && <SectionIcon className="sidebar-group-icon size-[var(--icon-size-sm)] shrink-0" strokeWidth={1.8} aria-hidden="true" />}
                <span className="sidebar-group-label flex-1">{section.title}</span>
                <ChevronRight
                  className={`sidebar-group-chevron size-[var(--icon-size-xs)] shrink-0 transition-transform ${sectionOpen ? 'rotate-90' : ''}`}
                  strokeWidth={1.8}
                  aria-hidden="true"
                />
              </button>

              <div id={groupId} className="sidebar-nav-group grid gap-[var(--spacing-2)] pl-[var(--spacing-14)]" hidden={!sectionOpen}>
                {section.items.map(item => {
                  const active = isActive(item);
                  return (
                    <Link
                      key={item.to}
                      to={item.to}
                      onClick={onNavigate}
                      aria-current={active ? 'page' : undefined}
                      title={item.label}
                      className={`relative flex min-h-[calc(var(--spacing)*42)] items-center gap-[var(--spacing-12)] rounded-md px-[var(--spacing-12)] text-md transition-colors duration-150 ${
                        active ? 'bg-aux-pink font-bold text-aux-pink-ink' : 'text-ink-secondary hover:bg-surface-hover hover:text-ink'
                      }`}
                    >
                      {active && <span className="absolute -left-[var(--spacing-14)] inset-y-[var(--spacing-8)] w-[3px] rounded-r bg-accent" aria-hidden="true" />}
                      <item.icon className={`size-[var(--icon-size-sm)] shrink-0 ${active ? 'text-accent' : 'text-ink-tertiary'}`} strokeWidth={1.8} aria-hidden="true" />
                      <span className="nav-label min-w-0 flex-1 truncate">{item.label}</span>
                    </Link>
                  );
                })}
              </div>
            </div>
          );
        })}
      </nav>

      <a
        href="http://localhost:5173/"
        className="mt-[var(--spacing-20)] flex min-h-[var(--button-height-md)] items-center gap-[var(--spacing-12)] border-t border-border-subtle px-[var(--spacing-12)] pt-[var(--spacing-16)] text-md text-ink-secondary hover:text-accent"
        title="返回前台"
      >
        <span className="shrink-0" aria-hidden="true">←</span>
        <span className="sidebar-return-label">返回前台</span>
      </a>
    </aside>
  );
};
