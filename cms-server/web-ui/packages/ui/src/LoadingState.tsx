import React from 'react';
import { LoaderCircle } from 'lucide-react';

export interface LoadingStateProps {
  message: string;
  // 是否占满整屏；仅 console 口径使用
  fullScreen?: boolean;
  // 视觉口径：reader 为读者门户，console 为后台控制台
  appearance: 'reader' | 'console';
}

export const LoadingState: React.FC<LoadingStateProps> = ({ message, fullScreen = false, appearance }) => {
  if (appearance === 'console') {
    return (
      <div className={`${fullScreen ? 'min-h-screen bg-canvas' : 'py-20'} flex items-center justify-center`}>
        <div className="flex items-center gap-2 text-sm text-fg-3">
          <LoaderCircle className="w-4 h-4 animate-spin" strokeWidth={1.5} />
          <span>{message}</span>
        </div>
      </div>
    );
  }
  return (
    <div className="py-24 flex flex-col items-center gap-3" role="status">
      <div className="size-6 border-2 border-line-strong border-t-fg-2 rounded-full animate-spin" />
      <p className="text-meta text-fg-3">{message}</p>
    </div>
  );
};
