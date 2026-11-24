import React from 'react';

interface LoadingStateProps {
  message: string;
}

export const LoadingState: React.FC<LoadingStateProps> = ({ message }) => (
  <div className="py-[calc(var(--spacing)*96)] flex flex-col items-center gap-[calc(var(--spacing)*12)]" role="status">
    <div className="size-[var(--spacing-24)] border-2 border-border-strong border-t-accent rounded-full animate-spin" aria-hidden="true" />
    <p className="text-sm text-ink-tertiary">{message}</p>
  </div>
);
