import React from 'react';

interface ErrorBoundaryProps {
  // 变化时清除错误状态，例如路由切换后让新页面重新渲染
  resetKey?: unknown;
  children?: React.ReactNode;
}

interface ErrorBoundaryState {
  error: Error | null;
  resetKey: unknown;
}

export class ErrorBoundary extends React.Component<ErrorBoundaryProps, ErrorBoundaryState> {
  state: ErrorBoundaryState = { error: null, resetKey: this.props.resetKey };

  static getDerivedStateFromError(error: Error): Partial<ErrorBoundaryState> {
    return { error };
  }

  static getDerivedStateFromProps(props: ErrorBoundaryProps, state: ErrorBoundaryState) {
    return props.resetKey === state.resetKey ? null : { error: null, resetKey: props.resetKey };
  }

  componentDidCatch(error: Error, info: React.ErrorInfo) {
    console.error('[ErrorBoundary] stack:\n' + (error.stack ?? String(error)), '\ncomponentStack:', info.componentStack);
  }

  render() {
    if (this.state.error) {
      return (
        <div className="p-[var(--spacing-32)] text-sm text-red-700">
          页面渲染出错：{this.state.error.message}（完整堆栈见浏览器控制台）
        </div>
      );
    }
    return this.props.children;
  }
}
