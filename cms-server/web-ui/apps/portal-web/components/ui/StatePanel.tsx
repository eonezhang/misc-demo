import React from 'react';
import { cn } from '../../lib/cn';

interface StatePanelProps {
  title: string;
  description?: React.ReactNode;
  action?: React.ReactNode;
  tone?: 'neutral' | 'danger';
}

const toneClasses: Record<NonNullable<StatePanelProps['tone']>, string> = {
  neutral: 'text-ink',
  danger: 'text-danger',
};

/** 加载失败、内容为空等整块状态提示 */
export const StatePanel: React.FC<StatePanelProps> = ({ title, description, action, tone = 'neutral' }) => (
  <div className="max-w-md mx-auto py-[calc(var(--spacing)*96)] text-center">
    <h2 className={cn('text-xl font-semibold', toneClasses[tone])}>{title}</h2>
    {description ? <p className="mt-[calc(var(--spacing)*8)] text-md text-ink-secondary leading-relaxed">{description}</p> : null}
    {action ? <div className="mt-[calc(var(--spacing)*24)]">{action}</div> : null}
  </div>
);
