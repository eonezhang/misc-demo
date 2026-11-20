import React from 'react';

interface PageHeaderProps {
  title: React.ReactNode;
  description?: React.ReactNode;
  actions?: React.ReactNode;
}

// 每个页面统一的页头：标题 + 一句说明 + 右侧操作（一个主操作、至多一个次要操作）
export const PageHeader: React.FC<PageHeaderProps> = ({ title, description, actions }) => (
  <header className="flex flex-col gap-4 pb-6 sm:flex-row sm:items-end sm:justify-between">
    <div className="min-w-0">
      <h1 className="font-serif text-2xl font-semibold leading-tight text-fg sm:text-[28px]">{title}</h1>
      {description && <p className="mt-2 text-sm text-fg-2">{description}</p>}
    </div>
    {actions && <div className="flex shrink-0 items-center gap-2">{actions}</div>}
  </header>
);
