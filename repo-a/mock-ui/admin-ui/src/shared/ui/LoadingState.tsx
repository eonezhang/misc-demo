import React from 'react';
import { RefreshCw } from 'lucide-react';

interface LoadingStateProps {
  message: string;
  fullScreen?: boolean;
}

export const LoadingState: React.FC<LoadingStateProps> = ({ message, fullScreen = false }) => (
  <div className={`${fullScreen ? 'min-h-screen bg-gray-50' : 'py-20'} flex items-center justify-center`}>
    <div className="flex flex-col items-center gap-3">
      <RefreshCw className="w-8 h-8 text-indigo-600 animate-spin" />
      <span className="text-sm font-medium text-gray-600">{message}</span>
    </div>
  </div>
);
