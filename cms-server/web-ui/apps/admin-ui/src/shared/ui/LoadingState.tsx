import React from 'react';
import { LoaderCircle } from 'lucide-react';

interface LoadingStateProps {
  message: string;
  fullScreen?: boolean;
}

export const LoadingState: React.FC<LoadingStateProps> = ({ message, fullScreen = false }) => (
  <div className={`${fullScreen ? 'min-h-screen bg-canvas' : 'py-[var(--spacing-80)]'} flex items-center justify-center`}>
    <div className="flex items-center gap-[var(--spacing-8)] text-sm text-fg-3">
      <LoaderCircle className="w-[var(--spacing-16)] h-[var(--spacing-16)] animate-spin" strokeWidth={1.5} />
      <span>{message}</span>
    </div>
  </div>
);
