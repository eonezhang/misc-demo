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
    <section className="min-h-[60vh] auth-page-shell grid place-items-center" id="page-login">
      <div className="shell grid grid-cols-1 lg:grid-cols-[1fr_calc(var(--spacing)*460)] gap-[calc(var(--spacing)*36)] lg:gap-[calc(var(--spacing)*80)] items-center">
        {/* 左侧说明区 auth-intro */}
        <div className="max-w-[calc(var(--spacing)*500)] mx-auto lg:mx-0 text-center lg:text-left">
          <Link
            to="/"
            className="inline-flex items-center gap-[calc(var(--spacing)*10)] text-[calc(var(--spacing)*21)] font-display tracking-tight text-ink mb-[calc(var(--spacing)*28)] lg:mb-[calc(var(--spacing)*52)] select-none"
            aria-label="知间首页"
          >
            <BrandMark size="md" />
            <span>知间</span>
          </Link>

          <Eyebrow>Welcome back</Eyebrow>
          <h1 className="text-3xl sm:text-4xl lg:text-[clamp(calc(var(--spacing)*34),4vw,calc(var(--spacing)*52))] font-bold text-ink leading-[1.18] tracking-[-0.02em] mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*18)]">
            欢迎回来。<br />
            <span className="text-accent">继续你的阅读。</span>
          </h1>
          <p className="mt-[calc(var(--spacing)*0)] text-base text-ink-secondary leading-[1.6]">
            登录后可收藏文章、关注栏目，并在下次访问时快速找到上次读到的位置。
          </p>

          <div className="flex flex-wrap justify-center lg:justify-start gap-[calc(var(--spacing)*10)] mt-[calc(var(--spacing)*28)] select-none" aria-label="登录权益">
            <span className="px-[calc(var(--spacing)*12)] py-[calc(var(--spacing)*7)] rounded-full bg-surface border border-border-subtle text-ink-secondary text-[calc(var(--spacing)*13)]">
              个人收藏
            </span>
            <span className="px-[calc(var(--spacing)*12)] py-[calc(var(--spacing)*7)] rounded-full bg-surface border border-border-subtle text-ink-secondary text-[calc(var(--spacing)*13)]">
              阅读进度
            </span>
            <span className="px-[calc(var(--spacing)*12)] py-[calc(var(--spacing)*7)] rounded-full bg-surface border border-border-subtle text-ink-secondary text-[calc(var(--spacing)*13)]">
              栏目关注
            </span>
          </div>
        </div>

        {/* 右侧登录卡片 auth-card */}
        <div className="px-[var(--spacing-20)] py-[var(--spacing-24)] sm:p-[calc(var(--spacing)*36)] border border-border-subtle rounded-[calc(var(--spacing)*18)] sm:rounded-[calc(var(--spacing)*22)] bg-surface shadow-e3">
          <h2 className="text-[calc(var(--spacing)*26)] font-bold text-ink mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*6)]">登录账号</h2>
          <p className="text-[calc(var(--spacing)*14)] text-ink-tertiary mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*28)]">使用手机号或邮箱登录</p>

          <form onSubmit={handleSubmit} noValidate>
            {/* 账号字段 */}
            <div className="mb-[calc(var(--spacing)*18)]">
              <label htmlFor="loginAccount" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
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
                className="w-full h-[calc(var(--spacing)*48)] px-[calc(var(--spacing)*14)] border border-border-input rounded-[calc(var(--spacing)*11)] bg-input text-ink text-[calc(var(--spacing)*14)] transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-160 placeholder:text-ink-placeholder focus:border-accent aria-invalid:border-danger"
              />
              {accountError && (
                <p className="mt-[calc(var(--spacing)*6)] text-[calc(var(--spacing)*12)] text-danger font-semibold" id="loginAccountError">
                  {accountError}
                </p>
              )}
            </div>

            {/* 密码字段 */}
            <div className="mb-[calc(var(--spacing)*18)]">
              <div className="flex justify-between items-center mb-[calc(var(--spacing)*8)]">
                <label htmlFor="loginPassword" className="text-[calc(var(--spacing)*14)] font-semibold text-ink">
                  密码
                </label>
                <Link to="/forgot" className="border-0 bg-transparent text-accent text-[calc(var(--spacing)*13)] cursor-pointer p-[calc(var(--spacing)*0)] hover:underline">
                  忘记密码？
                </Link>
              </div>

              <div className="flex gap-[calc(var(--spacing)*8)]">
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
                  className="flex-1 min-w-[calc(var(--spacing)*0)] h-[calc(var(--spacing)*48)] px-[calc(var(--spacing)*14)] border border-border-input rounded-[calc(var(--spacing)*11)] bg-input text-ink text-[calc(var(--spacing)*14)] transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-160 placeholder:text-ink-placeholder focus:border-accent aria-invalid:border-danger"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  aria-label={showPassword ? '隐藏密码' : '显示密码'}
                  className="min-w-[calc(var(--spacing)*50)] border border-border-subtle rounded-[calc(var(--spacing)*10)] bg-page text-ink-secondary text-[calc(var(--spacing)*13)] cursor-pointer grid place-items-center hover:border-border-strong hover:text-ink transition-colors select-none"
                >
                  {showPassword ? '隐藏' : '显示'}
                </button>
              </div>

              {passwordError && (
                <p className="mt-[calc(var(--spacing)*6)] text-[calc(var(--spacing)*12)] text-danger font-semibold" id="loginPasswordError">
                  {passwordError}
                </p>
              )}
            </div>

            {/* 记住登录状态 */}
            <label className="flex items-start gap-[calc(var(--spacing)*9)] text-[calc(var(--spacing)*13)] text-ink-secondary cursor-pointer mt-[calc(var(--spacing)*4)] mb-[calc(var(--spacing)*20)] select-none">
              <input
                type="checkbox"
                name="remember"
                checked={remember}
                onChange={e => setRemember(e.target.checked)}
                className="size-[calc(var(--spacing)*17)] mt-[calc(var(--spacing)*2)] accent-accent shrink-0"
              />
              <span>记住登录状态</span>
            </label>

            {/* 登录提交按钮 */}
            <button
              type="submit"
              className="w-full min-h-[calc(var(--spacing)*44)] mt-[calc(var(--spacing)*4)] inline-flex items-center justify-center gap-[calc(var(--spacing)*8)] rounded-[calc(var(--spacing)*11)] font-semibold text-[calc(var(--spacing)*14)] bg-accent text-on-accent shadow-accent hover:bg-accent-hover transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-180 hover:-translate-y-[calc(var(--spacing)*1)] active:translate-y-0 active:scale-[0.985] cursor-pointer select-none"
            >
              登录
            </button>

            {/* 分割线 */}
            <div className="flex items-center gap-[calc(var(--spacing)*12)] my-[calc(var(--spacing)*24)] text-xs text-ink-tertiary select-none before:content-[''] before:h-[calc(var(--spacing)*1)] before:flex-1 before:bg-border-subtle after:content-[''] after:h-[calc(var(--spacing)*1)] after:flex-1 after:bg-border-subtle">
              <span>其他登录方式</span>
            </div>

            {/* 第三方登录按钮行 */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-[calc(var(--spacing)*10)]">
              <button
                type="button"
                onClick={() => showNotice('第三方登录需在接入真实账号服务后开放')}
                className="min-h-[calc(var(--spacing)*44)] inline-flex items-center justify-center gap-[calc(var(--spacing)*8)] rounded-[calc(var(--spacing)*11)] border border-border-subtle bg-surface text-ink text-[calc(var(--spacing)*14)] font-semibold hover:border-border-strong hover:bg-input transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-180 hover:-translate-y-[calc(var(--spacing)*1)] active:translate-y-0 active:scale-[0.985] cursor-pointer select-none"
              >
                微信登录
              </button>
              <button
                type="button"
                onClick={() => showNotice('第三方登录需在接入真实账号服务后开放')}
                className="min-h-[calc(var(--spacing)*44)] inline-flex items-center justify-center gap-[calc(var(--spacing)*8)] rounded-[calc(var(--spacing)*11)] border border-border-subtle bg-surface text-ink text-[calc(var(--spacing)*14)] font-semibold hover:border-border-strong hover:bg-input transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-180 hover:-translate-y-[calc(var(--spacing)*1)] active:translate-y-0 active:scale-[0.985] cursor-pointer select-none"
              >
                QQ 登录
              </button>
            </div>
          </form>

          {/* 切换到注册链接 */}
          <p className="mt-[calc(var(--spacing)*24)] text-center text-ink-secondary text-[calc(var(--spacing)*14)]">
            还没有账号？
            <Link to="/register" className="text-accent font-bold hover:underline ml-[calc(var(--spacing)*4)]">
              免费注册
            </Link>
          </p>
        </div>
      </div>
    </section>
  );
};

