import React from 'react';
import { Moon, Sun } from 'lucide-react';
import { useThemePreference } from '../model/useThemePreference';

export const ThemeToggle: React.FC = () => {
  const { resolved, toggleResolved } = useThemePreference();
  const isDark = resolved === 'dark';
  const label = isDark ? '切换到浅色模式' : '切换到深色模式';

  return (
    <button
      type="button"
      role="switch"
      aria-checked={isDark}
      onClick={toggleResolved}
      aria-label={label}
      title={label}
      className="size-[calc(var(--spacing)*40)] grid place-items-center rounded-full border border-border-subtle bg-surface text-ink-secondary hover:border-border-strong hover:text-ink cursor-pointer transition-colors"
    >
      {isDark ? (
        <Sun className="size-[calc(var(--spacing)*19)]" strokeWidth={1.7} aria-hidden="true" />
      ) : (
        <Moon className="size-[calc(var(--spacing)*19)]" strokeWidth={1.7} aria-hidden="true" />
      )}
    </button>
  );
};

