import React, { useCallback, useEffect, useRef, useState } from 'react';
import { CheckCircle2, AlertTriangle, XCircle, X } from 'lucide-react';
import { errorMessage } from '../api';

export type ToastType = 'success' | 'warning' | 'error';

export interface ToastMessage {
  id: string;
  type: ToastType;
  text: string;
}

const TOAST_DURATION_MS = 4000;

export function useToasts() {
  const [toasts, setToasts] = useState<ToastMessage[]>([]);
  const timers = useRef(new Set<ReturnType<typeof setTimeout>>());

  useEffect(() => {
    const pending = timers.current;
    return () => pending.forEach(clearTimeout);
  }, []);

  const dismissToast = useCallback((id: string) => {
    setToasts(prev => prev.filter(t => t.id !== id));
  }, []);

  const addToast = useCallback((type: ToastType, text: string) => {
    const id = `${Date.now()}-${Math.random().toString(36).slice(2)}`;
    setToasts(prev => [...prev, { id, type, text }]);
    const timer = setTimeout(() => {
      timers.current.delete(timer);
      setToasts(prev => prev.filter(t => t.id !== id));
    }, TOAST_DURATION_MS);
    timers.current.add(timer);
  }, []);

  return { toasts, addToast, dismissToast };
}

// 查询失败时弹出一次错误提示（错误对象变化才会再次提示）
export function useErrorToast(error: unknown, fallback: string, addToast: (type: ToastType, text: string) => void) {
  useEffect(() => {
    if (error) addToast('error', errorMessage(error, fallback));
  }, [error, fallback, addToast]);
}

interface ToastProps {
  toasts: ToastMessage[];
  onDismiss: (id: string) => void;
}

export const ToastContainer: React.FC<ToastProps> = ({ toasts, onDismiss }) => {
  return (
    <div className="fixed top-[var(--spacing-64)] right-[var(--spacing-24)] z-50 space-y-[var(--spacing-8)] max-w-sm w-full pointer-events-none">
      {toasts.map(t => (
        <div
          key={t.id}
          role="status"
          className="pointer-events-auto p-[var(--spacing-12)] rounded-xl bg-surface border border-line shadow-[0_8px_24px_rgba(0,0,0,0.08)] flex items-start gap-[var(--spacing-10)] text-sm text-fg"
        >
          {t.type === 'success' ? (
            <CheckCircle2 className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-forest shrink-0 mt-[var(--spacing-2)]" strokeWidth={1.5} />
          ) : t.type === 'warning' ? (
            <AlertTriangle className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-warning shrink-0 mt-[var(--spacing-2)]" strokeWidth={1.5} />
          ) : (
            <XCircle className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-danger shrink-0 mt-[var(--spacing-2)]" strokeWidth={1.5} />
          )}

          <div className="flex-1 leading-5">{t.text}</div>

          <button
            type="button"
            onClick={() => onDismiss(t.id)}
            aria-label="关闭提示"
            className="text-fg-3 hover:text-fg shrink-0 transition-colors cursor-pointer"
          >
            <X className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
          </button>
        </div>
      ))}
    </div>
  );
};
