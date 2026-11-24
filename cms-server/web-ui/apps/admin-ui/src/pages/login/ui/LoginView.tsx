import React, { useState } from 'react';
import type { LoginCredentials } from '@/entities/session';
import { errorMessage } from '@/shared/api';
import { ui } from '@/shared/ui';
import { AlertCircle } from 'lucide-react';

interface LoginViewProps {
  onLogin: (credentials: LoginCredentials) => Promise<void>;
}

// 仅 dev 环境预置的演示账号（见 mock-ui/AGENTS.md）
const DEMO_ACCOUNTS = [
  { username: 'superadmin', password: 'DevSuperAdmin123', role: '平台超级管理员' },
  { username: 'demo-admin', password: 'DevDemoPassword123', role: '站点管理员' },
  { username: 'demo-editor', password: 'DevDemoPassword123', role: '编辑' },
  { username: 'demo-auditor', password: 'DevDemoPassword123', role: '审核员' },
];

export const LoginView: React.FC<LoginViewProps> = ({ onLogin }) => {
  const [username, setUsername] = useState('demo-editor');
  const [password, setPassword] = useState('DevDemoPassword123');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);

    try {
      await onLogin({ username, password });
    } catch (err: unknown) {
      setError(errorMessage(err, '登录失败，请检查账号密码'));
    } finally {
      setLoading(false);
    }
  };

  const handleFillDemo = (u: string, p: string) => {
    setUsername(u);
    setPassword(p);
    setError(null);
  };

  return (
    <div className="min-h-screen bg-canvas flex flex-col items-center justify-center px-[var(--layout-gutter-sm)] py-[var(--spacing-48)]">
      <div className="w-full max-w-sm">
        <div className="flex items-center gap-[var(--spacing-10)]">
          <span
            aria-hidden="true"
            className="grid size-[var(--spacing-32)] -rotate-3 place-items-center rounded-md bg-accent text-on-accent"
          >
            <span className="flex flex-col gap-[var(--spacing-4)]">
              <span className="block h-[3px] w-[var(--spacing-14)] rounded-pill bg-current" />
              <span className="block h-[3px] w-[var(--spacing-18)] rounded-pill bg-current" />
              <span className="block h-[3px] w-[var(--spacing-10)] rounded-pill bg-current" />
            </span>
          </span>
          <span className="text-xl font-bold text-ink">知间 <span className="text-sm text-ink-tertiary">CMS</span></span>
        </div>
        <h1 className="mt-[var(--spacing-32)] text-3xl font-semibold text-ink">登录内容管理后台</h1>
        <p className="mt-[var(--spacing-8)] text-sm text-fg-2">撰写、审校、发布稿件，并管理站点与成员</p>

        <form className="mt-[var(--spacing-32)] space-y-[var(--spacing-16)]" onSubmit={handleSubmit}>
          {error && (
            <div className={ui.noticeDanger} role="alert">
              <AlertCircle className="w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0 mt-[var(--spacing-2)]" strokeWidth={1.5} />
              <span>{error}</span>
            </div>
          )}

          <div>
            <label htmlFor="login-username" className={ui.label}>
              用户名
            </label>
            <input
              id="login-username"
              type="text"
              autoComplete="username"
              required
              value={username}
              onChange={e => setUsername(e.target.value)}
              className={`${ui.input} h-[var(--input-height-lg)]!`}
            />
          </div>

          <div>
            <label htmlFor="login-password" className={ui.label}>
              密码
            </label>
            <input
              id="login-password"
              type="password"
              autoComplete="current-password"
              required
              value={password}
              onChange={e => setPassword(e.target.value)}
              className={`${ui.input} h-[var(--input-height-lg)]!`}
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className={`${ui.btnPrimary} h-[var(--button-height-lg)]! w-full`}
          >
            {loading ? '正在登录' : '登录'}
          </button>
        </form>

        {/* 开发环境演示账号 */}
        <div className="mt-[var(--spacing-40)] pt-[var(--spacing-24)] border-t border-line">
          <div className="text-meta text-fg-3">开发环境演示账号，点击填入</div>
          <div className="mt-[var(--spacing-12)] grid grid-cols-2 gap-[var(--spacing-8)]">
            {DEMO_ACCOUNTS.map(a => (
              <button
                key={a.username}
                type="button"
                onClick={() => handleFillDemo(a.username, a.password)}
                aria-pressed={username === a.username}
                className={`px-[var(--spacing-12)] py-[var(--spacing-8)] rounded-lg border text-left transition-colors cursor-pointer ${
                  username === a.username ? 'border-forest/40 bg-forest-soft' : 'border-line bg-surface hover:bg-raised'
                }`}
              >
                <div className="font-mono text-meta text-fg">{a.username}</div>
                <div className="mt-[var(--spacing-2)] text-xs text-fg-3">{a.role}</div>
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
