import React from 'react';
import { cn } from '../../lib/cn';

interface EyebrowProps extends React.HTMLAttributes<HTMLParagraphElement> {
  children: React.ReactNode;
}

export const Eyebrow: React.FC<EyebrowProps> = ({ className, children, ...props }) => {
  return (
    <p
      className={cn(
        'mb-[var(--spacing-8)] text-accent font-bold text-xs tracking-wider uppercase select-none',
        className
      )}
      {...props}
    >
      {children}
    </p>
  );
};
