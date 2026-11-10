import React from 'react';
import { CheckCircle2, AlertTriangle, XCircle, X } from 'lucide-react';

export interface ToastMessage {
  id: string;
  type: 'success' | 'warning' | 'error';
  text: string;
}

interface ToastProps {
  toasts: ToastMessage[];
  onDismiss: (id: string) => void;
}

export const ToastContainer: React.FC<ToastProps> = ({ toasts, onDismiss }) => {
  return (
    <div className="fixed top-5 right-5 z-50 space-y-2 max-w-sm w-full pointer-events-none">
      {toasts.map(t => (
        <div
          key={t.id}
          className={`pointer-events-auto p-3.5 rounded-xl shadow-xl border flex items-start gap-2.5 text-xs text-white transition-all transform translate-y-0 ${
            t.type === 'success'
              ? 'bg-[#294c36] border-[#396348]'
              : t.type === 'warning'
              ? 'bg-[#8c672b] border-[#a57b36]'
              : 'bg-[#822b2b] border-[#9c3939]'
          }`}
        >
          {t.type === 'success' ? (
            <CheckCircle2 className="w-4 h-4 text-[#8fe2a4] shrink-0 mt-0.5" />
          ) : t.type === 'warning' ? (
            <AlertTriangle className="w-4 h-4 text-[#f7d58a] shrink-0 mt-0.5" />
          ) : (
            <XCircle className="w-4 h-4 text-[#f7a6a6] shrink-0 mt-0.5" />
          )}

          <div className="flex-1 leading-relaxed">{t.text}</div>

          <button
            type="button"
            onClick={() => onDismiss(t.id)}
            className="text-white/60 hover:text-white shrink-0 ml-1"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      ))}
    </div>
  );
};
