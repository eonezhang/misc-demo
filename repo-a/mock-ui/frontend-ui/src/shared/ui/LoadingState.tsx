import React from 'react';

interface LoadingStateProps {
  message: string;
}

export const LoadingState: React.FC<LoadingStateProps> = ({ message }) => (
  <div className="py-24 text-center">
    <div className="inline-block w-8 h-8 border-3 border-forest border-t-transparent rounded-full animate-spin mb-3" />
    <p className="text-xs text-[#7d9180] font-serif">{message}</p>
  </div>
);
