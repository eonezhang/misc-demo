import React from 'react';

interface ErrorBoundaryProps {
  // 变化时清除错误状态，例如路由切换后让新页面重新渲染
  resetKey?: unknown;
  fallback?: (error: Error) => React.ReactNode;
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
    console.error('[ErrorBoundary]', error, info.componentStack);
  }

  render() {
    const { error } = this.state;
    if (!error) return this.props.children;
    if (this.props.fallback) return this.props.fallback(error);
    return (
      <div className="py-[calc(var(--spacing)*96)] text-center text-sm text-danger">
        页面渲染出错：{error.message}（完整堆栈见浏览器控制台）
      </div>
    );
  }
}
