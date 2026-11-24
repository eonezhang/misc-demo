import React, { useEffect, useState } from 'react';
import { cn } from '../../lib/cn';

type NoticeListener = (msg: string) => void;
const listeners = new Set<NoticeListener>();

/**
 * 全局浮层提示调用器
 */
export function showNotice(message: string): void {
  listeners.forEach(fn => fn(message));
}

export const Notice: React.FC = () => {
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    let timer: ReturnType<typeof setTimeout> | undefined;

    const handler: NoticeListener = (msg) => {
      setMessage(msg);
      if (timer) clearTimeout(timer);
      timer = setTimeout(() => {
        setMessage(null);
      }, 2800);
    };

    listeners.add(handler);
    return () => {
      listeners.delete(handler);
      if (timer) clearTimeout(timer);
    };
  }, []);

  if (!message) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      className={cn(
        'fixed z-[100] left-1/2 bottom-[calc(var(--spacing)*24)] -translate-x-1/2 max-w-[min(calc(var(--spacing)*520),calc(100%-calc(var(--spacing)*32)))]',
        'bg-ink text-ink-inverse border border-border-subtle rounded-[calc(var(--spacing)*12)] px-[var(--spacing-18)] py-[var(--spacing-12)]',
        'shadow-e4 text-sm text-center animate-in fade-in slide-in-from-bottom-2 duration-200'
      )}
    >
      {message}
    </div>
  );
};
