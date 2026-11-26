import { useCallback, useSyncExternalStore } from 'react';

export type ThemePreference = 'light' | 'dark' | 'system';
export type ResolvedTheme = 'light' | 'dark';

interface ThemeState {
  preference: ThemePreference;
  resolved: ResolvedTheme;
}

// 与 index.html 首屏脚本、前台共用同一个键
const STORAGE_KEY = 'zhijian-theme';
const DARK_QUERY = '(prefers-color-scheme: dark)';

const listeners = new Set<() => void>();
let current: ThemeState | undefined;
let stopWatchingSystem: (() => void) | null = null;

function readPreference(): ThemePreference {
  try {
    const stored = localStorage.getItem(STORAGE_KEY);
    return stored === 'light' || stored === 'dark' || stored === 'system' ? stored : 'system';
  } catch {
    return 'system';
  }
}

function resolve(preference: ThemePreference): ResolvedTheme {
  if (preference !== 'system') return preference;
  return window.matchMedia(DARK_QUERY).matches ? 'dark' : 'light';
}

function applyToDocument({ preference, resolved }: ThemeState) {
  const root = document.documentElement;
  root.dataset.themePref = preference;
  root.dataset.themeResolved = resolved;
  // 浏览器外壳色取自令牌，不在代码里复制色值
  const color = getComputedStyle(root).getPropertyValue('--color-bg-page').trim();
  const meta = document.querySelector('meta[name="theme-color"]');
  if (meta && color) meta.setAttribute('content', color);
}

function commit(preference: ThemePreference, persist: boolean) {
  current = { preference, resolved: resolve(preference) };
  if (persist) {
    try {
      localStorage.setItem(STORAGE_KEY, preference);
    } catch {
      // 存储不可用时仅本次会话生效
    }
  }
  applyToDocument(current);
  listeners.forEach(notify => notify());
}

function getSnapshot(): ThemeState {
  if (!current) {
    const preference = readPreference();
    current = { preference, resolved: resolve(preference) };
  }
  return current;
}

function onSystemChange() {
  if (getSnapshot().preference === 'system') commit('system', false);
}

// 系统配色监听按订阅者引用计数，最后一个订阅者离开时才摘除
function subscribe(listener: () => void) {
  listeners.add(listener);
  if (listeners.size === 1) {
    const media = window.matchMedia(DARK_QUERY);
    media.addEventListener('change', onSystemChange);
    stopWatchingSystem = () => media.removeEventListener('change', onSystemChange);
  }
  return () => {
    listeners.delete(listener);
    if (listeners.size === 0) {
      stopWatchingSystem?.();
      stopWatchingSystem = null;
    }
  };
}

/** 全局共享的主题偏好：顶栏开关与设置页按钮组读写同一份状态 */
export function useThemePreference() {
  const { preference, resolved } = useSyncExternalStore(subscribe, getSnapshot);
  const setPreference = useCallback((next: ThemePreference) => commit(next, true), []);
  const toggleResolved = useCallback(() => commit(getSnapshot().resolved === 'dark' ? 'light' : 'dark', true), []);
  return { preference, resolved, setPreference, toggleResolved };
}
