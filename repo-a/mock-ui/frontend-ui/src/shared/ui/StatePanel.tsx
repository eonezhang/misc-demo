import React from 'react';

interface StatePanelProps {
  title: string;
  description?: React.ReactNode;
  action?: React.ReactNode;
  tone?: 'neutral' | 'danger';
}

/** 加载失败、内容为空等整块状态提示 */
export const StatePanel: React.FC<StatePanelProps> = ({ title, description, action, tone = 'neutral' }) => (
  <div className="max-w-md mx-auto py-24 text-center">
    <h2 className={`font-serif text-xl font-semibold ${tone === 'danger' ? 'text-danger' : 'text-fg'}`}>{title}</h2>
    {description ? <p className="mt-2 text-sm text-fg-2 leading-relaxed">{description}</p> : null}
    {action ? <div className="mt-6">{action}</div> : null}
  </div>
);
