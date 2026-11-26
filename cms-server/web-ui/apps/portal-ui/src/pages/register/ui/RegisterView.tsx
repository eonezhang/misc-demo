import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { BrandMark, Eyebrow, showNotice } from '../../../shared/ui';

function isEmail(value: string) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value);
}

function isPhone(value: string) {
  return /^1[3-9]\d{9}$/.test(value);
}

export const RegisterView: React.FC = () => {
  const [account, setAccount] = useState('');
  const [code, setCode] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [agreed, setAgreed] = useState(false);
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
      setAccountError('请输入有效的手机号或邮箱');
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

    if (!agreed) {
      showNotice('请先阅读并同意用户协议和隐私政策');
      valid = false;
    }

    if (valid) {
      showNotice('账号创建成功 · 这是界面原型，未连接账号服务');
      setTimeout(() => {
        navigate('/login');
      }, 600);
    }
  };

  return (
    <section className="min-h-[60vh] auth-page-shell grid place-items-center" id="page-register">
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

          <Eyebrow>Join 知间</Eyebrow>
          <h1 className="text-3xl sm:text-4xl lg:text-[clamp(calc(var(--spacing)*34),4vw,calc(var(--spacing)*52))] font-bold text-ink leading-[1.18] tracking-tight mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*18)]">
            从今天起，<br />
            <span className="text-accent">读得更合心意。</span>
          </h1>
          <p className="mt-[calc(var(--spacing)*0)] text-base text-ink-secondary leading-[1.6]">
            创建账号，收藏你喜欢的文章，关注感兴趣的栏目，让每一次浏览都有迹可循。
          </p>

          <div className="flex flex-wrap justify-center lg:justify-start gap-[calc(var(--spacing)*10)] mt-[calc(var(--spacing)*28)] select-none" aria-label="注册权益">
            <span className="px-[calc(var(--spacing)*12)] py-[calc(var(--spacing)*7)] rounded-full bg-surface border border-border-subtle text-ink-secondary text-[calc(var(--spacing)*13)]">
              专属收藏夹
            </span>
            <span className="px-[calc(var(--spacing)*12)] py-[calc(var(--spacing)*7)] rounded-full bg-surface border border-border-subtle text-ink-secondary text-[calc(var(--spacing)*13)]">
              个性化推荐
            </span>
            <span className="px-[calc(var(--spacing)*12)] py-[calc(var(--spacing)*7)] rounded-full bg-surface border border-border-subtle text-ink-secondary text-[calc(var(--spacing)*13)]">
              持续阅读
            </span>
          </div>
        </div>

        {/* 右侧注册卡片 auth-card */}
        <div className="px-[var(--spacing-20)] py-[var(--spacing-24)] sm:p-[calc(var(--spacing)*36)] border border-border-subtle rounded-[calc(var(--spacing)*18)] sm:rounded-[calc(var(--spacing)*22)] bg-surface shadow-e3">
          <h2 className="text-[calc(var(--spacing)*26)] font-bold text-ink mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*6)]">创建账号</h2>
          <p className="text-[calc(var(--spacing)*14)] text-ink-tertiary mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*28)]">只需几步，便可开始你的阅读旅程</p>

          <form onSubmit={handleSubmit} noValidate>
            {/* 账号 */}
            <div className="mb-[calc(var(--spacing)*18)]">
              <label htmlFor="registerAccount" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                手机号或邮箱
              </label>
              <input
                id="registerAccount"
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
                <p className="mt-[calc(var(--spacing)*6)] text-[calc(var(--spacing)*12)] text-danger font-semibold">
                  {accountError}
                </p>
              )}
            </div>

            {/* 验证码 */}
            <div className="mb-[calc(var(--spacing)*18)]">
              <label htmlFor="verifyCode" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                验证码
              </label>
              <div className="flex gap-[calc(var(--spacing)*8)]">
                <input
                  id="verifyCode"
                  name="code"
                  type="text"
                  inputMode="numeric"
                  placeholder="请输入验证码"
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
                  id="codeButton"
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

            {/* 设置密码 */}
            <div className="mb-[calc(var(--spacing)*18)]">
              <label htmlFor="registerPassword" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                设置密码
              </label>
              <div className="flex gap-[calc(var(--spacing)*8)]">
                <input
                  id="registerPassword"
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
              <p className="mt-[calc(var(--spacing)*6)] text-[calc(var(--spacing)*12)] text-ink-tertiary">至少 8 位，包含字母和数字</p>
              {passwordError && (
                <p className="mt-[calc(var(--spacing)*6)] text-[calc(var(--spacing)*12)] text-danger font-semibold">
                  {passwordError}
                </p>
              )}
            </div>

            {/* 确认密码 */}
            <div className="mb-[calc(var(--spacing)*18)]">
              <label htmlFor="confirmPassword" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                确认密码
              </label>
              <input
                id="confirmPassword"
                name="confirm"
                type="password"
                autoComplete="new-password"
                placeholder="再次输入密码"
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

            {/* 协议勾选 */}
            <label className="flex items-start gap-[calc(var(--spacing)*9)] text-[calc(var(--spacing)*13)] text-ink-secondary cursor-pointer mt-[calc(var(--spacing)*4)] mb-[calc(var(--spacing)*20)] select-none">
              <input
                type="checkbox"
                id="agreeTerms"
                checked={agreed}
                onChange={e => setAgreed(e.target.checked)}
                className="size-[calc(var(--spacing)*17)] mt-[calc(var(--spacing)*2)] accent-accent shrink-0"
              />
              <span>
                我已阅读并同意{' '}
                <Link to="/legal?doc=terms" className="text-accent underline underline-offset-3">
                  用户协议
                </Link>
                {' '}和{' '}
                <Link to="/legal?doc=privacy" className="text-accent underline underline-offset-3">
                  隐私政策
                </Link>
              </span>
            </label>

            {/* 创建账号按钮 */}
            <button
              type="submit"
              className="w-full min-h-[calc(var(--spacing)*44)] mt-[calc(var(--spacing)*4)] inline-flex items-center justify-center gap-[calc(var(--spacing)*8)] rounded-[calc(var(--spacing)*11)] font-semibold text-[calc(var(--spacing)*14)] bg-accent text-on-accent shadow-accent hover:bg-accent-hover transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-180 hover:-translate-y-[calc(var(--spacing)*1)] active:translate-y-0 active:scale-[0.985] cursor-pointer select-none"
            >
              创建账号
            </button>
          </form>

          {/* 切换去登录 */}
          <p className="mt-[calc(var(--spacing)*24)] text-center text-ink-secondary text-[calc(var(--spacing)*14)]">
            已有账号？
            <Link to="/login" className="text-accent font-bold hover:underline ml-[calc(var(--spacing)*4)]">
              去登录
            </Link>
          </p>
        </div>
      </div>
    </section>
  );
};

