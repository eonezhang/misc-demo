import React from 'react';
import { LoaderCircle } from 'lucide-react';

export interface LoadingStateProps {
  message: string;
  fullScreen?: boolean;
  appearance?: 'reader' | 'console';
}

export const LoadingState: React.FC<LoadingStateProps> = ({
  message,
  fullScreen = false,
  appearance = 'reader',
}) => {
  if (appearance === 'console') {
    return (
      <div
        className={`${fullScreen ? 'min-h-screen bg-canvas' : 'py-[var(--spacing-80)]'} flex items-center justify-center`}
        role="status"
      >
        <div className="flex items-center gap-[var(--spacing-8)] text-sm text-fg-3">
          <LoaderCircle
            className="h-[var(--spacing-16)] w-[var(--spacing-16)] animate-spin"
            strokeWidth={1.5}
            aria-hidden="true"
          />
          <span>{message}</span>
        </div>
      </div>
    );
  }
  return (
    <div
      className="flex flex-col items-center gap-[calc(var(--spacing)*12)] py-[calc(var(--spacing)*96)]"
      role="status"
    >
      <div
        className="size-[var(--spacing-24)] animate-spin rounded-full border-2 border-border-strong border-t-accent"
        aria-hidden="true"
      />
      <p className="text-sm text-ink-tertiary">{message}</p>
    </div>
  );
};
