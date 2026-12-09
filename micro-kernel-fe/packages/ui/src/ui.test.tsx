/**
 * ui 单测：PluginErrorBoundary 错误隔离与 resetToken、PluginLoadingState、
 * ShellLayout 导航渲染与语言切换。
 */

import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { useState } from 'react';
import {
  PluginErrorBoundary,
  PluginLoadingState,
  ShellLayout,
} from './index.js';

function Boom({ message }: { message: string }): never {
  throw new Error(message);
}

describe('PluginErrorBoundary', () => {
  it('子组件抛错时显示错误面板（role=alert），不影响外部', () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    render(
      <PluginErrorBoundary pluginId="p1" resetToken="/plugins/p1/home">
        <Boom message="render exploded" />
      </PluginErrorBoundary>,
    );
    expect(screen.getByRole('alert')).toBeInTheDocument();
    expect(screen.getByText(/render exploded/)).toBeInTheDocument();
    consoleError.mockRestore();
  });

  it('resetToken 变化时重置边界（恢复渲染）', async () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    function Harness(): React.ReactNode {
      const [token, setToken] = useState('/a');
      const [broken, setBroken] = useState(true);
      return (
        <div>
          <button type="button" onClick={() => { setToken('/b'); setBroken(false); }}>
            navigate-away
          </button>
          <PluginErrorBoundary pluginId="p1" resetToken={token}>
            {broken ? <Boom message="boom-once" /> : <p>recovered-content</p>}
          </PluginErrorBoundary>
        </div>
      );
    }
    render(<Harness />);
    expect(screen.getByText(/boom-once/)).toBeInTheDocument();
    fireEvent.click(screen.getByText('navigate-away'));
    await waitFor(() => expect(screen.getByText('recovered-content')).toBeInTheDocument());
    consoleError.mockRestore();
  });

  it('安全信息截断超过 200 字符', () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    const long = 'x'.repeat(500);
    render(
      <PluginErrorBoundary pluginId="p" resetToken="t">
        <Boom message={long} />
      </PluginErrorBoundary>,
    );
    expect(screen.getByText(/\.\.\./)).toBeInTheDocument();
    consoleError.mockRestore();
  });
});

describe('PluginLoadingState', () => {
  it('渲染 role=status 与插件 ID', () => {
    render(<PluginLoadingState pluginId="greeting" />);
    expect(screen.getByRole('status')).toBeInTheDocument();
    expect(screen.getByText(/greeting/)).toBeInTheDocument();
  });
});

describe('ShellLayout', () => {
  const locales = [{ code: 'en', label: 'English' }, { code: 'zh-CN', label: '中文' }];

  it('渲染品牌、导航项与 testId；onNavigate 拦截左键点击', () => {
    const onNavigate = vi.fn();
    render(
      <ShellLayout
        brand="Micro Kernel"
        navItems={[
          { id: 'n1', label: 'Home', href: '/', testId: 'nav-home' },
          { id: 'n2', label: 'Greeting', href: '/plugins/greeting/home', testId: 'nav-greeting' },
        ]}
        onNavigate={onNavigate}
      >
        <p>content-x</p>
      </ShellLayout>,
    );
    expect(screen.getByText('Micro Kernel')).toBeInTheDocument();
    expect(screen.getByTestId('nav-greeting')).toHaveTextContent('Greeting');
    fireEvent.click(screen.getByTestId('nav-greeting'));
    expect(onNavigate).toHaveBeenCalledWith('/plugins/greeting/home');
  });

  it('修饰键点击不拦截（保持浏览器默认行为）', () => {
    const onNavigate = vi.fn();
    render(
      <ShellLayout brand="b" navItems={[{ id: 'n1', label: 'L', href: '/x' }]} onNavigate={onNavigate}>
        <p>c</p>
      </ShellLayout>,
    );
    fireEvent.click(screen.getByText('L'), { ctrlKey: true });
    expect(onNavigate).not.toHaveBeenCalled();
  });

  it('语言切换回调收到所选 locale', () => {
    const onLanguageChange = vi.fn();
    render(
      <ShellLayout brand="b" navItems={[]} onLanguageChange={onLanguageChange} availableLocales={locales} currentLocale="en">
        <p>c</p>
      </ShellLayout>,
    );
    fireEvent.change(screen.getByLabelText('Language'), { target: { value: 'zh-CN' } });
    expect(onLanguageChange).toHaveBeenCalledWith('zh-CN');
  });
});
