import React from 'react';
import { cn } from '../../lib/cn';

interface KickerProps {
  children: React.ReactNode;
  className?: string;
}

/** 杂志栏头：一条短线加栏目名。站点的签名细节，只用来标记栏目 */
export const Kicker: React.FC<KickerProps> = ({ children, className = '' }) => (
  <span className={cn('inline-flex items-center gap-[var(--spacing-8)] text-xs font-medium text-ink-tertiary', className)}>
    <span aria-hidden="true" className="w-[var(--spacing-16)] h-px bg-current" />
    <span>{children}</span>
  </span>
);
