import React from 'react';

interface ErrorBoundaryState {
  error: Error | null;
}

export class ErrorBoundary extends React.Component<React.PropsWithChildren, ErrorBoundaryState> {
  state: ErrorBoundaryState = { error: null };

  static getDerivedStateFromError(error: Error): ErrorBoundaryState {
    return { error };
  }

  componentDidCatch(error: Error, info: React.ErrorInfo) {
    console.error('[ErrorBoundary] stack:\n' + (error.stack ?? String(error)), '\ncomponentStack:', info.componentStack);
  }

  render() {
    if (this.state.error) {
      return (
        <div className="p-8 text-sm text-red-700">
          页面渲染出错：{this.state.error.message}（完整堆栈见浏览器控制台）
        </div>
      );
    }
    return this.props.children;
  }
}
