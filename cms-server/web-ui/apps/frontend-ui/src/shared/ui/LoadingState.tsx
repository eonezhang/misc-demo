import React from 'react';

interface LoadingStateProps {
  message: string;
}

export const LoadingState: React.FC<LoadingStateProps> = ({ message }) => (
  <div className="py-24 flex flex-col items-center gap-3" role="status">
    <div className="size-6 border-2 border-line-strong border-t-fg-2 rounded-full animate-spin" />
    <p className="text-meta text-fg-3">{message}</p>
  </div>
);
