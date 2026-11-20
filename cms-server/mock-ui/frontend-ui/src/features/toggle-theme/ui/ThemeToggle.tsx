import React from 'react';
import { Moon, Sun } from 'lucide-react';
import { useTheme } from '../model/useTheme';

export const ThemeToggle: React.FC = () => {
  const { theme, toggleTheme } = useTheme();
  const isDark = theme === 'dark';
  const label = isDark ? '切换到亮色' : '切换到暗色';

  return (
    <button
      type="button"
      onClick={toggleTheme}
      aria-label={label}
      title={label}
      className="inline-flex items-center justify-center size-9 rounded-lg text-fg-2 hover:text-fg hover:bg-raised transition-colors duration-150"
    >
      {isDark ? <Sun className="size-[18px]" strokeWidth={1.5} /> : <Moon className="size-[18px]" strokeWidth={1.5} />}
    </button>
  );
};
