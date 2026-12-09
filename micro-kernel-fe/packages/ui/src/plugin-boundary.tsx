/**
 * 插件边界组件：独立 ErrorBoundary、Suspense 包装。
 * 每个插件页面使用该边界；路径变化时重置。
 */

import { Component, Suspense, type ErrorInfo, type ReactNode } from 'react';

export interface PluginBoundaryProps {
  pluginId: string;
  /** 显示名称（可选）。 */
  title?: string;
  onRetry?: () => void;
  children: ReactNode;
}

interface BoundaryState {
  error: Error | null;
  /** 触发重置的 key。 */
  resetKey: string;
}

export class PluginErrorBoundary extends Component<
  PluginBoundaryProps & { resetToken: string },
  BoundaryState
> {
  override state: BoundaryState = { error: null, resetKey: '' };

  static getDerivedStateFromError(error: Error): Partial<BoundaryState> {
    return { error };
  }

  override componentDidCatch(error: Error, info: ErrorInfo): void {
    // 避免输出完整堆栈到 UI；仅用于诊断
    if (typeof console !== 'undefined') {
      console.error(`[mkfe] plugin "${this.props.pluginId}" render error`, error.message, info.componentStack);
    }
  }

  override componentDidUpdate(): void {
    if (this.state.error && this.props.resetToken !== this.state.resetKey) {
      this.setState({ error: null, resetKey: this.props.resetToken });
    }
  }

  override render(): ReactNode {
    const { error } = this.state;
    if (error) {
      return (
        <section
          role="alert"
          data-plugin={this.props.pluginId}
          aria-live="polite"
          style={errorPanelStyle}
        >
          <h3 style={errorTitleStyle}>
            {this.props.title ?? 'Plugin'} failed to render
          </h3>
          <p style={errorMessageStyle}>{safeMessage(error)}</p>
          {this.props.onRetry ? (
            <button type="button" onClick={this.props.onRetry} style={retryButtonStyle}>
              Retry
            </button>
          ) : null}
        </section>
      );
    }
    return this.props.children;
  }
}

/** 导出重置 API：路径变化时 PluginOutlet 传入新 resetToken。 */
export function PluginBoundary(props: PluginBoundaryProps & { resetToken?: string }): ReactNode {
  return (
    <PluginErrorBoundary
      {...props}
      resetToken={props.resetToken ?? ''}
    >
      <Suspense fallback={<PluginLoadingState pluginId={props.pluginId} />}>
        {props.children}
      </Suspense>
    </PluginErrorBoundary>
  );
}

export function PluginLoadingState({ pluginId }: { pluginId: string }): ReactNode {
  return (
    <section
      role="status"
      data-plugin={pluginId}
      aria-live="polite"
      style={loadingStyle}
    >
      Loading {pluginId}...
    </section>
  );
}

function safeMessage(error: Error): string {
  const text = error.message || String(error);
  return text.length > 200 ? `${text.slice(0, 197)}...` : text;
}

const errorPanelStyle: React.CSSProperties = {
  padding: '16px',
  borderRadius: 'var(--mkfe-radius-md, 8px)',
  border: '1px solid var(--mkfe-color-border, #e2e4e9)',
  background: 'var(--mkfe-color-bg, #fff)',
};

const errorTitleStyle: React.CSSProperties = {
  margin: '0 0 8px',
  color: 'var(--mkfe-color-danger, #dc2626)',
  fontSize: '1rem',
};

const errorMessageStyle: React.CSSProperties = {
  margin: '0 0 12px',
  color: 'var(--mkfe-color-fg-muted, #5b6068)',
  fontSize: '0.875rem',
  fontFamily: 'ui-monospace, monospace',
};

const retryButtonStyle: React.CSSProperties = {
  padding: '6px 14px',
  borderRadius: 'var(--mkfe-radius-md, 8px)',
  border: 'none',
  background: 'var(--mkfe-color-primary, #2563eb)',
  color: 'var(--mkfe-color-primary-fg, #fff)',
  cursor: 'pointer',
};

const loadingStyle: React.CSSProperties = {
  padding: '16px',
  color: 'var(--mkfe-color-fg-muted, #5b6068)',
};
