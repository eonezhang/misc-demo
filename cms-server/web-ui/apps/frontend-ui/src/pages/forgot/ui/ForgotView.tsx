import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { BrandMark, Eyebrow, showNotice } from '../../../shared/ui';

function isEmail(value: string) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value);
}

function isPhone(value: string) {
  return /^1[3-9]\d{9}$/.test(value);
}

export const ForgotView: React.FC = () => {
  const [account, setAccount] = useState('');
  const [code, setCode] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [countdown, setCountdown] = useState<number | null>(null);

  const [accountError, setAccountError] = useState('');
  const [codeError, setCodeError] = useState('');
  const [passwordError, setPasswordError] = useState('');
  const [confirmError, setConfirmError] = useState('');
  const navigate = useNavigate();

  const handleSendCode = () => {
    if (countdown !== null) return;
    const trimmed = account.trim();
    if (!isPhone(trimmed) && !isEmail(trimmed)) {
      setAccountError('请先填写有效的手机号或邮箱');
      return;
    }
    setAccountError('');
    setCountdown(60);
    showNotice(`验证码已发送至 ${trimmed}（演示环境：任意 4 位数字均可）`);
    const timer = setInterval(() => {
      setCountdown(prev => {
        if (prev === null || prev <= 1) {
          clearInterval(timer);
          return null;
        }
        return prev - 1;
      });
    }, 1000);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    let valid = true;

    const trimmedAccount = account.trim();
    if (!isPhone(trimmedAccount) && !isEmail(trimmedAccount)) {
      setAccountError('请输入注册时使用的手机号或邮箱');
      valid = false;
    } else {
      setAccountError('');
    }

    if (!code.trim() || code.trim().length < 4) {
      setCodeError('请输入 4 位验证码');
      valid = false;
    } else {
      setCodeError('');
    }

    if (password.length < 8 || !/[a-zA-Z]/.test(password) || !/\d/.test(password)) {
      setPasswordError('密码需至少 8 位并包含字母和数字');
      valid = false;
    } else {
      setPasswordError('');
    }

    if (confirmPassword !== password) {
      setConfirmError('两次输入的密码不一致');
      valid = false;
    } else {
      setConfirmError('');
    }

    if (valid) {
      showNotice('密码重置成功 · 请使用新密码登录');
      setTimeout(() => {
        navigate('/login');
      }, 600);
    }
  };

  return (
    <section className="min-h-[60vh] auth-page-shell grid place-items-center" id="page-forgot">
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

          <Eyebrow>Password reset</Eyebrow>
          <h1 className="text-3xl sm:text-4xl lg:text-[clamp(calc(var(--spacing)*34),4vw,calc(var(--spacing)*52))] font-bold text-ink leading-[1.18] tracking-tight mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*18)]">
            别担心，<br />
            <span className="text-accent">三步找回阅读。</span>
          </h1>
          <p className="mt-[calc(var(--spacing)*0)] text-base text-ink-secondary leading-[1.6]">
            验证你的手机号或邮箱，设置新密码后即可继续收藏和阅读。
          </p>

          <ol className="list-none p-[calc(var(--spacing)*0)] m-[calc(var(--spacing)*0)] space-y-[calc(var(--spacing)*12)] mt-[calc(var(--spacing)*26)] select-none">
            <li className="flex items-center gap-[calc(var(--spacing)*10)] text-sm text-ink-secondary">
              <span className="size-[calc(var(--spacing)*26)] rounded-full grid place-items-center bg-aux-mint text-aux-mint-ink font-bold text-xs shrink-0">
                1
              </span>
              <span>填写注册账号</span>
            </li>
            <li className="flex items-center gap-[calc(var(--spacing)*10)] text-sm text-ink-secondary">
              <span className="size-[calc(var(--spacing)*26)] rounded-full grid place-items-center bg-aux-mint text-aux-mint-ink font-bold text-xs shrink-0">
                2
              </span>
              <span>输入验证码</span>
            </li>
            <li className="flex items-center gap-[calc(var(--spacing)*10)] text-sm text-ink-secondary">
              <span className="size-[calc(var(--spacing)*26)] rounded-full grid place-items-center bg-aux-mint text-aux-mint-ink font-bold text-xs shrink-0">
                3
              </span>
              <span>设置新密码</span>
            </li>
          </ol>
        </div>

        {/* 右侧重置卡片 auth-card */}
        <div className="px-[var(--spacing-20)] py-[var(--spacing-24)] sm:p-[calc(var(--spacing)*36)] border border-border-subtle rounded-[calc(var(--spacing)*18)] sm:rounded-[calc(var(--spacing)*22)] bg-surface shadow-e3">
          <h2 className="text-[calc(var(--spacing)*26)] font-bold text-ink mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*6)]">重置密码</h2>
          <p className="text-[calc(var(--spacing)*14)] text-ink-tertiary mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*28)]">我们会向你的账号发送验证码</p>

          <form onSubmit={handleSubmit} noValidate>
            {/* 账号 */}
            <div className="mb-[calc(var(--spacing)*18)]">
              <label htmlFor="forgotAccount" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                手机号或邮箱
              </label>
              <input
                id="forgotAccount"
                name="account"
                type="text"
                autoComplete="username"
                placeholder="请输入注册时使用的账号"
                value={account}
                onChange={e => {
                  setAccount(e.target.value);
                  if (accountError) setAccountError('');
                }}
                aria-invalid={accountError ? 'true' : 'false'}
                className="w-full h-[calc(var(--spacing)*48)] px-[calc(var(--spacing)*14)] border border-border-input rounded-[calc(var(--spacing)*11)] bg-input text-ink text-[calc(var(--spacing)*14)] transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-160 placeholder:text-ink-placeholder focus:border-accent aria-invalid:border-danger"
              />
              {accountError && (
                <p className="mt-[calc(var(--spacing)*6)] text-[calc(var(--spacing)*12)] text-danger font-semibold">
                  {accountError}
                </p>
              )}
            </div>

            {/* 验证码 */}
            <div className="mb-[calc(var(--spacing)*18)]">
              <label htmlFor="forgotCode" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                验证码
              </label>
              <div className="flex gap-[calc(var(--spacing)*8)]">
                <input
                  id="forgotCode"
                  name="code"
                  type="text"
                  inputMode="numeric"
                  placeholder="请输入 4 位验证码"
                  value={code}
                  onChange={e => {
                    setCode(e.target.value);
                    if (codeError) setCodeError('');
                  }}
                  aria-invalid={codeError ? 'true' : 'false'}
                  className="flex-1 min-w-[calc(var(--spacing)*0)] h-[calc(var(--spacing)*48)] px-[calc(var(--spacing)*14)] border border-border-input rounded-[calc(var(--spacing)*11)] bg-input text-ink text-[calc(var(--spacing)*14)] transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-160 placeholder:text-ink-placeholder focus:border-accent aria-invalid:border-danger"
                />
                <button
                  type="button"
                  id="forgotCodeButton"
                  onClick={handleSendCode}
                  disabled={countdown !== null}
                  className="w-[calc(var(--spacing)*116)] min-h-[calc(var(--spacing)*48)] px-[calc(var(--spacing)*10)] rounded-[calc(var(--spacing)*11)] border border-border-subtle bg-surface text-ink text-[calc(var(--spacing)*13)] font-semibold hover:border-border-strong hover:bg-input disabled:opacity-50 disabled:cursor-not-allowed transition-colors select-none cursor-pointer shrink-0"
                >
                  {countdown !== null ? `${countdown} 秒后重发` : '获取验证码'}
                </button>
              </div>
              <p className="mt-[calc(var(--spacing)*6)] text-[calc(var(--spacing)*12)] text-ink-tertiary">演示环境：任意 4 位数字均可</p>
              {codeError && (
                <p className="mt-[calc(var(--spacing)*6)] text-[calc(var(--spacing)*12)] text-danger font-semibold">
                  {codeError}
                </p>
              )}
            </div>

            {/* 新密码 */}
            <div className="mb-[calc(var(--spacing)*18)]">
              <label htmlFor="forgotPassword" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                新密码
              </label>
              <div className="flex gap-[calc(var(--spacing)*8)]">
                <input
                  id="forgotPassword"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="new-password"
                  placeholder="至少 8 位，包含字母和数字"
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
                <p className="mt-[calc(var(--spacing)*6)] text-[calc(var(--spacing)*12)] text-danger font-semibold">
                  {passwordError}
                </p>
              )}
            </div>

            {/* 确认新密码 */}
            <div className="mb-[calc(var(--spacing)*18)]">
              <label htmlFor="forgotConfirm" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                确认新密码
              </label>
              <input
                id="forgotConfirm"
                name="confirm"
                type="password"
                autoComplete="new-password"
                placeholder="再次输入新密码"
                value={confirmPassword}
                onChange={e => {
                  setConfirmPassword(e.target.value);
                  if (confirmError) setConfirmError('');
                }}
                aria-invalid={confirmError ? 'true' : 'false'}
                className="w-full h-[calc(var(--spacing)*48)] px-[calc(var(--spacing)*14)] border border-border-input rounded-[calc(var(--spacing)*11)] bg-input text-ink text-[calc(var(--spacing)*14)] transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-160 placeholder:text-ink-placeholder focus:border-accent aria-invalid:border-danger"
              />
              {confirmError && (
                <p className="mt-[calc(var(--spacing)*6)] text-[calc(var(--spacing)*12)] text-danger font-semibold">
                  {confirmError}
                </p>
              )}
            </div>

            {/* 确认重置按钮 */}
            <button
              type="submit"
              className="w-full min-h-[calc(var(--spacing)*44)] mt-[calc(var(--spacing)*4)] inline-flex items-center justify-center gap-[calc(var(--spacing)*8)] rounded-[calc(var(--spacing)*11)] font-semibold text-[calc(var(--spacing)*14)] bg-accent text-on-accent shadow-accent hover:bg-accent-hover transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-180 hover:-translate-y-[calc(var(--spacing)*1)] active:translate-y-0 active:scale-[0.985] cursor-pointer select-none"
            >
              确认重置
            </button>
          </form>

          {/* 切换去登录 */}
          <p className="mt-[calc(var(--spacing)*24)] text-center text-ink-secondary text-[calc(var(--spacing)*14)]">
            想起密码了？
            <Link to="/login" className="text-accent font-bold hover:underline ml-[calc(var(--spacing)*4)]">
              去登录
            </Link>
          </p>
        </div>
      </div>
    </section>
  );
};

