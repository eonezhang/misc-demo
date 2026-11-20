import React from 'react';

interface KickerProps {
  children: React.ReactNode;
  className?: string;
}

/** 杂志栏头：一条短线加栏目名。站点的签名细节，只用来标记栏目 */
export const Kicker: React.FC<KickerProps> = ({ children, className = '' }) => (
  <span className={`inline-flex items-center gap-2 text-meta font-medium text-kicker ${className}`}>
    <span aria-hidden="true" className="w-4 h-px bg-current" />
    <span>{children}</span>
  </span>
);
