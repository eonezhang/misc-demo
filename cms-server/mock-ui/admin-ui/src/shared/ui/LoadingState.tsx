import React from 'react';
import { LoaderCircle } from 'lucide-react';

interface LoadingStateProps {
  message: string;
  fullScreen?: boolean;
}

export const LoadingState: React.FC<LoadingStateProps> = ({ message, fullScreen = false }) => (
  <div className={`${fullScreen ? 'min-h-screen bg-canvas' : 'py-20'} flex items-center justify-center`}>
    <div className="flex items-center gap-2 text-sm text-fg-3">
      <LoaderCircle className="w-4 h-4 animate-spin" strokeWidth={1.5} />
      <span>{message}</span>
    </div>
  </div>
);
