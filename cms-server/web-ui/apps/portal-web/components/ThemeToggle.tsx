"use client";

import { useEffect, useState } from "react";
import { Moon, Sun } from "lucide-react";

const STORAGE_KEY = "zhijian-theme";
const DARK_QUERY = "(prefers-color-scheme: dark)";

type ResolvedTheme = "light" | "dark";

function resolvedTheme(): ResolvedTheme {
  const stored = document.documentElement.dataset.themeResolved;
  return stored === "dark" ? "dark" : "light";
}

export function ThemeToggle() {
  const [isDark, setIsDark] = useState(false);

  useEffect(() => {
    const media = window.matchMedia(DARK_QUERY);
    const update = () => {
      if (document.documentElement.dataset.themePref === "system") {
        document.documentElement.dataset.themeResolved = media.matches ? "dark" : "light";
      }
      setIsDark(resolvedTheme() === "dark");
    };
    update();
    media.addEventListener("change", update);
    return () => media.removeEventListener("change", update);
  }, []);

  const toggleTheme = () => {
    const next: ResolvedTheme = resolvedTheme() === "dark" ? "light" : "dark";
    document.documentElement.dataset.themePref = next;
    document.documentElement.dataset.themeResolved = next;
    setIsDark(next === "dark");
    try {
      localStorage.setItem(STORAGE_KEY, next);
    } catch {
      // 存储不可用时仅本次会话生效。
    }
  };

  const label = isDark ? "切换到浅色模式" : "切换到深色模式";

  return (
    <button
      type="button"
      role="switch"
      aria-checked={isDark}
      aria-label={label}
      title={label}
      onClick={toggleTheme}
      className="grid size-[var(--button-size-icon)] cursor-pointer place-items-center rounded-full border border-border-subtle bg-surface text-ink-secondary transition-colors hover:border-border-strong hover:text-ink"
    >
      {isDark ? (
        <Sun className="size-[calc(var(--spacing)*19)]" strokeWidth={1.7} aria-hidden="true" />
      ) : (
        <Moon className="size-[calc(var(--spacing)*19)]" strokeWidth={1.7} aria-hidden="true" />
      )}
    </button>
  );
}
