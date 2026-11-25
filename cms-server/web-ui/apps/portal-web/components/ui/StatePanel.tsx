import React from "react";

interface StatePanelProps {
  title: string;
  description?: React.ReactNode;
}

/** 加载失败、内容为空等整块状态提示 */
export const StatePanel: React.FC<StatePanelProps> = ({ title, description }) => (
  <div className="max-w-md mx-auto py-[var(--spacing-96)] text-center">
    <h2 className="text-xl font-semibold text-ink">{title}</h2>
    {description ? (
      <p className="mt-[var(--spacing-8)] text-md text-ink-secondary leading-relaxed">
        {description}
      </p>
    ) : null}
  </div>
);
