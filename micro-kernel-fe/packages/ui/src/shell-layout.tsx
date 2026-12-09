/**
 * Shell 布局：导航、语言切换、插件状态区。由 Shell 注入具体内容；
 * 本组件只提供结构（保持 UI 包与业务解耦）。
 */

import type { ReactNode } from 'react';

export interface NavItem {
  id: string;
  label: string;
  href: string;
  /** 可选：测试选择器。 */
  testId?: string;
}

export interface ShellLayoutProps {
  brand: string;
  navItems: readonly NavItem[];
  /** 语言切换回调。 */
  onLanguageChange?: (locale: string) => void;
  availableLocales?: readonly { code: string; label: string }[];
  currentLocale?: string;
  /** SPA 导航回调：提供时普通左键点击不触发整页刷新。 */
  onNavigate?: (href: string) => void;
  children: ReactNode;
}

export function ShellLayout(props: ShellLayoutProps): ReactNode {
  return (
    <div data-mkfe="shell" style={rootStyle}>
      <header style={headerStyle}>
        <span style={brandStyle}>{props.brand}</span>
        <nav aria-label="Primary" style={navStyle}>
          {props.navItems.map((item) => (
            <a
              key={item.id}
              href={item.href}
              data-testid={item.testId}
              style={navLinkStyle}
              onClick={handleNavClick(props.onNavigate, item.href)}
            >
              {item.label}
            </a>
          ))}
        </nav>
        {props.availableLocales && props.availableLocales.length > 0 ? (
          <select
            aria-label="Language"
            value={props.currentLocale}
            onChange={(event) => props.onLanguageChange?.(event.target.value)}
            style={selectStyle}
          >
            {props.availableLocales.map((locale) => (
              <option key={locale.code} value={locale.code}>
                {locale.label}
              </option>
            ))}
          </select>
        ) : null}
      </header>
      <main style={mainStyle}>{props.children}</main>
    </div>
  );
}

/** 生成导航点击处理器：SPA 模式下拦截普通左键点击；修饰键点击保持浏览器默认行为。 */
function handleNavClick(
  onNavigate: ((href: string) => void) | undefined,
  href: string,
): React.MouseEventHandler<HTMLAnchorElement> | undefined {
  if (!onNavigate) {
    return undefined;
  }
  return (event) => {
    if (event.defaultPrevented) return;
    if (event.button !== 0) return;
    if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    onNavigate(href);
  };
}

const rootStyle: React.CSSProperties = {
  minHeight: '100vh',
  background: 'var(--mkfe-color-bg-muted, #f5f6f8)',
  color: 'var(--mkfe-color-fg, #181a1f)',
};

const headerStyle: React.CSSProperties = {
  display: 'flex',
  alignItems: 'center',
  gap: '24px',
  padding: '12px 24px',
  background: 'var(--mkfe-color-bg, #fff)',
  borderBottom: '1px solid var(--mkfe-color-border, #e2e4e9)',
};

const brandStyle: React.CSSProperties = {
  fontWeight: 700,
};

const navStyle: React.CSSProperties = {
  display: 'flex',
  gap: '16px',
  flex: 1,
};

const navLinkStyle: React.CSSProperties = {
  color: 'var(--mkfe-color-primary, #2563eb)',
  textDecoration: 'none',
};

const selectStyle: React.CSSProperties = {
  padding: '4px 8px',
  borderRadius: 'var(--mkfe-radius-md, 8px)',
  border: '1px solid var(--mkfe-color-border, #e2e4e9)',
};

const mainStyle: React.CSSProperties = {
  padding: '24px',
  maxWidth: '960px',
  margin: '0 auto',
};
