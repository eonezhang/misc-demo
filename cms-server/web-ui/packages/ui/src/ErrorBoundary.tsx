import React from 'react';

export interface ErrorBoundaryProps {
  // 变化时清除错误状态，例如路由切换后让新页面重新渲染
  resetKey?: unknown;
  // 自定义错误呈现；不传时按 appearance 渲染默认错误块
  fallback?: (error: Error) => React.ReactNode;
  // 视觉口径：reader 为读者门户，console 为后台控制台
  appearance?: 'reader' | 'console';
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
    const appearance = this.props.appearance ?? 'reader';
    if (appearance === 'console') {
      console.error(
        '[ErrorBoundary] stack:\n' + (error.stack ?? String(error)),
        '\ncomponentStack:',
        info.componentStack
      );
      return;
    }
    console.error('[ErrorBoundary]', error, info.componentStack);
  }

  render() {
    const { error } = this.state;
    if (!error) return this.props.children;
    if (this.props.fallback) return this.props.fallback(error);
    if ((this.props.appearance ?? 'reader') === 'console') {
      return (
        <div className="p-[var(--spacing-32)] text-sm text-red-700">
          页面渲染出错：{error.message}（完整堆栈见浏览器控制台）
        </div>
      );
    }
    return (
      <div className="py-[calc(var(--spacing)*96)] text-center text-sm text-danger">
        页面渲染出错：{error.message}（完整堆栈见浏览器控制台）
      </div>
    );
  }
}
