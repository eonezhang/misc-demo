import React, { useState } from 'react';
import type { LoginCredentials } from '../../../entities/session';
import { errorMessage } from '../../../shared/api';
import { Lock, User, ArrowRight, ShieldCheck, AlertCircle } from 'lucide-react';

interface LoginViewProps {
  onLogin: (credentials: LoginCredentials) => Promise<void>;
}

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
    <div className="min-h-screen bg-[#faf9f5] flex flex-col justify-center py-12 sm:px-6 lg:px-8">
      <div className="sm:mx-auto sm:w-full sm:max-w-md text-center">
        <span className="w-12 h-12 rounded-2xl bg-forest text-white inline-grid place-items-center text-2xl font-serif shadow-md mb-3">
          ✳
        </span>
        <h2 className="font-serif text-3xl font-bold tracking-tight text-ink">
          TripCRM 内容管理后台
        </h2>
        <p className="mt-2 text-xs text-[#718573]">
          登录以进入站点内容创作、审校、发布与系统治理工作台
        </p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-md">
        <div className="bg-white py-8 px-6 shadow-xl rounded-2xl sm:px-10 border border-[#e2ebd9]">
          <form className="space-y-5" onSubmit={handleSubmit}>
            {error && (
              <div className="p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-red-700 flex items-start gap-2">
                <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
                <span>{error}</span>
              </div>
            )}

            <div>
              <label className="block text-xs font-semibold text-[#485e4c] mb-1">
                用户名
              </label>
              <div className="relative rounded-xl border border-[#d6e0d3] focus-within:border-forest overflow-hidden flex items-center px-3 bg-[#fbfdfa]">
                <User className="w-4 h-4 text-[#788e7b]" />
                <input
                  type="text"
                  required
                  value={username}
                  onChange={e => setUsername(e.target.value)}
                  className="w-full px-2.5 py-2.5 text-xs text-ink outline-none bg-transparent"
                  placeholder="请输入后台登录名..."
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#485e4c] mb-1">
                密码
              </label>
              <div className="relative rounded-xl border border-[#d6e0d3] focus-within:border-forest overflow-hidden flex items-center px-3 bg-[#fbfdfa]">
                <Lock className="w-4 h-4 text-[#788e7b]" />
                <input
                  type="password"
                  required
                  value={password}
                  onChange={e => setPassword(e.target.value)}
                  className="w-full px-2.5 py-2.5 text-xs text-ink outline-none bg-transparent"
                  placeholder="请输入密码..."
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full flex items-center justify-center gap-2 bg-forest hover:bg-forest-dark text-white py-2.5 px-4 rounded-xl text-xs font-bold tracking-wide shadow transition-colors disabled:opacity-50"
            >
              <span>{loading ? '正在验证身份...' : '登录工作台'}</span>
              <ArrowRight className="w-4 h-4" />
            </button>
          </form>

          {/* 开发环境快捷演示账号填充栏 */}
          <div className="mt-8 pt-6 border-t border-[#edf2ea] space-y-3">
            <div className="flex items-center gap-1.5 text-[11px] font-bold text-terracotta uppercase tracking-wider">
              <ShieldCheck className="w-3.5 h-3.5" />
              <span>开发演示账号一键填入 (预置角色)</span>
            </div>

            <div className="grid grid-cols-2 gap-2 text-xs">
              <button
                type="button"
                onClick={() => handleFillDemo('superadmin', 'DevSuperAdmin123')}
                className="p-2.5 rounded-xl border border-[#e1e9dc] bg-[#fbfdfa] hover:bg-forest-soft text-left transition-colors"
              >
                <div className="font-bold text-ink">superadmin</div>
                <div className="text-[10px] text-terracotta">平台超级管理员</div>
              </button>

              <button
                type="button"
                onClick={() => handleFillDemo('demo-admin', 'DevDemoPassword123')}
                className="p-2.5 rounded-xl border border-[#e1e9dc] bg-[#fbfdfa] hover:bg-forest-soft text-left transition-colors"
              >
                <div className="font-bold text-ink">demo-admin</div>
                <div className="text-[10px] text-forest">站点管理员 (ADMIN)</div>
              </button>

              <button
                type="button"
                onClick={() => handleFillDemo('demo-editor', 'DevDemoPassword123')}
                className="p-2.5 rounded-xl border border-[#e1e9dc] bg-[#fbfdfa] hover:bg-forest-soft text-left transition-colors"
              >
                <div className="font-bold text-ink">demo-editor</div>
                <div className="text-[10px] text-[#4f6b53]">内容创作者 (EDITOR)</div>
              </button>

              <button
                type="button"
                onClick={() => handleFillDemo('demo-auditor', 'DevDemoPassword123')}
                className="p-2.5 rounded-xl border border-[#e1e9dc] bg-[#fbfdfa] hover:bg-forest-soft text-left transition-colors"
              >
                <div className="font-bold text-ink">demo-auditor</div>
                <div className="text-[10px] text-[#2b5a91]">审核专员 (AUDITOR)</div>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
