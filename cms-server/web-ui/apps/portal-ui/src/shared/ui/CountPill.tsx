import React from 'react';
import { cn } from '../../lib/cn';

interface CountPillProps extends React.HTMLAttributes<HTMLSpanElement> {
  children: React.ReactNode;
}

export const CountPill: React.FC<CountPillProps> = ({ className, children, ...props }) => {
  return (
    <span
      className={cn(
        'inline-flex items-center px-[var(--spacing-14)] py-[var(--spacing-6)] rounded-pill bg-aux-mint text-aux-mint-ink font-semibold text-xs whitespace-nowrap select-none',
        className
      )}
      {...props}
    >
      {children}
    </span>
  );
};
