/**
 * AppFrame：插件根容器，挂载 data-plugin 属性以限定插件 CSS 作用域。
 */

import type { ReactNode } from 'react';

export function AppFrame(props: {
  pluginId: string;
  children: ReactNode;
}): ReactNode {
  return (
    <div data-plugin={props.pluginId} style={frameStyle}>
      {props.children}
    </div>
  );
}

const frameStyle: React.CSSProperties = {
  background: 'var(--mkfe-color-bg, #fff)',
  borderRadius: 'var(--mkfe-radius-lg, 12px)',
  border: '1px solid var(--mkfe-color-border, #e2e4e9)',
  padding: '20px',
  boxShadow: 'var(--mkfe-shadow-sm, 0 1px 2px rgb(0 0 0 / 0.06))',
};
