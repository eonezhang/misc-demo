import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { BrandMark, Eyebrow, showNotice } from '../../../shared/ui';

function isEmail(value: string) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value);
}

function isPhone(value: string) {
  return /^1[3-9]\d{9}$/.test(value);
}

export const LoginView: React.FC = () => {
  const [account, setAccount] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [remember, setRemember] = useState(false);
  const [accountError, setAccountError] = useState('');
  const [passwordError, setPasswordError] = useState('');
  const navigate = useNavigate();

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    let valid = true;

    const trimmedAccount = account.trim();
    if (!isPhone(trimmedAccount) && !isEmail(trimmedAccount)) {
      setAccountError('请输入有效的手机号或邮箱');
      valid = false;
    } else {
      setAccountError('');
    }

    if (password.length < 6) {
      setPasswordError('密码至少 6 位');
      valid = false;
    } else {
      setPasswordError('');
    }

    if (valid) {
      showNotice('登录验证通过 · 这是界面原型，未连接账号服务');
      setTimeout(() => {
        navigate('/account');
      }, 600);
    }
  };

  return (
    <section className="min-h-[60vh] py-[66px] pb-[90px] grid place-items-center" id="page-login">
      <div className="w-[min(calc(100%-48px),1200px)] mx-auto grid grid-cols-1 lg:grid-cols-[1fr_460px] gap-[40px] lg:gap-[80px] items-center">
        {/* 左侧说明区 auth-intro */}
        <div className="max-w-[500px]">
          <Link
            to="/"
            className="inline-flex items-center gap-[10px] text-[21px] font-[750] tracking-[-0.04em] text-ink mb-[52px] select-none"
            aria-label="知间首页"
          >
            <BrandMark size="md" />
            <span>知间</span>
          </Link>

          <Eyebrow>Welcome back</Eyebrow>
          <h1 className="text-3xl sm:text-4xl lg:text-[clamp(34px,4vw,52px)] font-bold text-ink leading-[1.18] tracking-[-0.02em] mt-0 mb-[18px]">
            欢迎回来。<br />
            <span className="text-accent">继续你的阅读。</span>
          </h1>
          <p className="mt-0 text-base text-ink-secondary leading-[1.6]">
            登录后可收藏文章、关注栏目，并在下次访问时快速找到上次读到的位置。
          </p>

          <div className="flex flex-wrap gap-[10px] mt-[28px] select-none" aria-label="登录权益">
            <span className="px-[12px] py-[7px] rounded-full bg-surface border border-border-subtle text-ink-secondary text-[13px]">
              个人收藏
            </span>
            <span className="px-[12px] py-[7px] rounded-full bg-surface border border-border-subtle text-ink-secondary text-[13px]">
              阅读进度
            </span>
            <span className="px-[12px] py-[7px] rounded-full bg-surface border border-border-subtle text-ink-secondary text-[13px]">
              栏目关注
            </span>
          </div>
        </div>

        {/* 右侧登录卡片 auth-card */}
        <div className="p-[36px] border border-border-subtle rounded-[22px] bg-surface shadow-e3">
          <h2 className="text-[26px] font-bold text-ink mt-0 mb-[6px]">登录账号</h2>
          <p className="text-[14px] text-ink-tertiary mt-0 mb-[28px]">使用手机号或邮箱登录</p>

          <form onSubmit={handleSubmit} noValidate>
            {/* 账号字段 */}
            <div className="mb-[18px]">
              <label htmlFor="loginAccount" className="block text-[14px] font-semibold text-ink mb-[8px]">
                手机号或邮箱
              </label>
              <input
                id="loginAccount"
                name="account"
                type="text"
                autoComplete="username"
                placeholder="请输入手机号或邮箱"
                value={account}
                onChange={e => {
                  setAccount(e.target.value);
                  if (accountError) setAccountError('');
                }}
                aria-invalid={accountError ? 'true' : 'false'}
                className="w-full h-[48px] px-[14px] border border-border-input rounded-[11px] bg-input text-ink text-[14px] outline-none transition-all duration-160 placeholder:text-ink-placeholder focus:border-accent focus:ring-2 focus:ring-focus-halo aria-invalid:border-danger"
              />
              {accountError && (
                <p className="mt-[6px] text-[12px] text-danger font-semibold" id="loginAccountError">
                  {accountError}
                </p>
              )}
            </div>

            {/* 密码字段 */}
            <div className="mb-[18px]">
              <div className="flex justify-between items-center mb-[8px]">
                <label htmlFor="loginPassword" className="text-[14px] font-semibold text-ink">
                  密码
                </label>
                <Link to="/forgot" className="border-0 bg-transparent text-accent text-[13px] cursor-pointer p-0 hover:underline">
                  忘记密码？
                </Link>
              </div>

              <div className="flex gap-[8px]">
                <input
                  id="loginPassword"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  placeholder="请输入密码"
                  value={password}
                  onChange={e => {
                    setPassword(e.target.value);
                    if (passwordError) setPasswordError('');
                  }}
                  aria-invalid={passwordError ? 'true' : 'false'}
                  className="flex-1 min-w-0 h-[48px] px-[14px] border border-border-input rounded-[11px] bg-input text-ink text-[14px] outline-none transition-all duration-160 placeholder:text-ink-placeholder focus:border-accent focus:ring-2 focus:ring-focus-halo aria-invalid:border-danger"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  aria-label={showPassword ? '隐藏密码' : '显示密码'}
                  className="min-w-[50px] border border-border-subtle rounded-[10px] bg-page text-ink-secondary text-[13px] cursor-pointer grid place-items-center hover:border-border-strong hover:text-ink transition-colors select-none"
                >
                  {showPassword ? '隐藏' : '显示'}
                </button>
              </div>

              {passwordError && (
                <p className="mt-[6px] text-[12px] text-danger font-semibold" id="loginPasswordError">
                  {passwordError}
                </p>
              )}
            </div>

            {/* 记住登录状态 */}
            <label className="flex items-start gap-[9px] text-[13px] text-ink-secondary cursor-pointer mt-[4px] mb-[20px] select-none">
              <input
                type="checkbox"
                name="remember"
                checked={remember}
                onChange={e => setRemember(e.target.checked)}
                className="size-[17px] mt-[2px] accent-accent shrink-0"
              />
              <span>记住登录状态</span>
            </label>

            {/* 登录提交按钮 */}
            <button
              type="submit"
              className="w-full min-h-[44px] mt-[4px] inline-flex items-center justify-center gap-[8px] rounded-[11px] font-semibold text-[14px] bg-accent text-on-accent shadow-accent hover:bg-accent-hover transition-all duration-180 hover:-translate-y-[1px] active:translate-y-0 active:scale-[0.985] cursor-pointer select-none"
            >
              登录
            </button>

            {/* 分割线 */}
            <div className="flex items-center gap-[12px] my-[24px] text-xs text-ink-tertiary select-none before:content-[''] before:h-[1px] before:flex-1 before:bg-border-subtle after:content-[''] after:h-[1px] after:flex-1 after:bg-border-subtle">
              <span>其他登录方式</span>
            </div>

            {/* 第三方登录按钮行 */}
            <div className="grid grid-cols-2 gap-[10px]">
              <button
                type="button"
                onClick={() => showNotice('第三方登录需在接入真实账号服务后开放')}
                className="min-h-[44px] inline-flex items-center justify-center gap-[8px] rounded-[11px] border border-border-subtle bg-surface text-ink text-[14px] font-semibold hover:border-border-strong hover:bg-input transition-all duration-180 hover:-translate-y-[1px] active:translate-y-0 active:scale-[0.985] cursor-pointer select-none"
              >
                微信登录
              </button>
              <button
                type="button"
                onClick={() => showNotice('第三方登录需在接入真实账号服务后开放')}
                className="min-h-[44px] inline-flex items-center justify-center gap-[8px] rounded-[11px] border border-border-subtle bg-surface text-ink text-[14px] font-semibold hover:border-border-strong hover:bg-input transition-all duration-180 hover:-translate-y-[1px] active:translate-y-0 active:scale-[0.985] cursor-pointer select-none"
              >
                QQ 登录
              </button>
            </div>
          </form>

          {/* 切换到注册链接 */}
          <p className="mt-[24px] text-center text-ink-secondary text-[14px]">
            还没有账号？
            <Link to="/register" className="text-accent font-bold hover:underline ml-1">
              免费注册
            </Link>
          </p>
        </div>
      </div>
    </section>
  );
};

