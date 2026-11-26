"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";

function handleLoginSubmit(event: FormEvent<HTMLFormElement>): void {
  event.preventDefault();
  // TODO: 接入读者登录服务、错误状态与登录成功后的个人中心导航。
}

function handleForgotPassword(): void {
  // TODO: 创建密码找回流程并连接对应页面或服务。
}

export function LoginForm() {
  const [showPassword, setShowPassword] = useState(false);

  return (
    <>
      <h2 className="mt-0 mb-[var(--spacing-6)] text-[calc(var(--spacing)*26)] font-bold text-ink">登录账号</h2>
      <p className="mt-0 mb-[var(--spacing-28)] text-[calc(var(--spacing)*14)] text-ink-tertiary">
        使用手机号或邮箱登录
      </p>
      <form onSubmit={handleLoginSubmit} noValidate>
        <div className="mb-[var(--spacing-18)]">
          <label htmlFor="loginAccount" className="mb-[var(--spacing-8)] block text-[calc(var(--spacing)*14)] font-semibold text-ink">
            手机号或邮箱
          </label>
          <input
            id="loginAccount"
            name="account"
            type="text"
            autoComplete="username"
            placeholder="请输入手机号或邮箱"
            className="h-[var(--input-height-lg)] w-full rounded-[var(--button-radius)] border border-border-input bg-input px-[var(--input-padding-x)] text-[calc(var(--spacing)*14)] text-ink placeholder:text-ink-placeholder focus:border-accent"
          />
        </div>
        <div className="mb-[var(--spacing-18)]">
          <div className="mb-[var(--spacing-8)] flex items-center justify-between">
            <label htmlFor="loginPassword" className="text-[calc(var(--spacing)*14)] font-semibold text-ink">
              密码
            </label>
            <button type="button" onClick={handleForgotPassword} className="cursor-pointer bg-transparent p-0 text-[calc(var(--spacing)*13)] text-accent hover:underline">
              忘记密码？
            </button>
          </div>
          <div className="flex gap-[var(--spacing-8)]">
            <input
              id="loginPassword"
              name="password"
              type={showPassword ? "text" : "password"}
              autoComplete="current-password"
              placeholder="请输入密码"
              className="h-[var(--input-height-lg)] min-w-0 flex-1 rounded-[var(--button-radius)] border border-border-input bg-input px-[var(--input-padding-x)] text-[calc(var(--spacing)*14)] text-ink placeholder:text-ink-placeholder focus:border-accent"
            />
            <button
              type="button"
              onClick={() => setShowPassword((visible) => !visible)}
              aria-label={showPassword ? "隐藏密码" : "显示密码"}
              className="grid min-w-[calc(var(--spacing)*50)] cursor-pointer place-items-center rounded-[calc(var(--spacing)*10)] border border-border-subtle bg-page text-[calc(var(--spacing)*13)] text-ink-secondary transition-colors hover:border-border-strong hover:text-ink"
            >
              {showPassword ? "隐藏" : "显示"}
            </button>
          </div>
        </div>
        <label className="mt-[var(--spacing-4)] mb-[var(--spacing-20)] flex cursor-pointer items-start gap-[calc(var(--spacing)*9)] text-[calc(var(--spacing)*13)] text-ink-secondary select-none">
          <input type="checkbox" name="remember" className="mt-[var(--spacing-2)] size-[calc(var(--spacing)*17)] shrink-0 accent-accent" />
          <span>记住登录状态</span>
        </label>
        <button
          type="submit"
          className="mt-[var(--spacing-4)] inline-flex min-h-[var(--button-height-md)] w-full cursor-pointer items-center justify-center rounded-[var(--button-radius)] bg-accent text-[calc(var(--spacing)*14)] font-semibold text-on-accent shadow-accent transition-colors hover:bg-accent-hover"
        >
          登录
        </button>
      </form>
      <p className="mt-[var(--spacing-24)] text-center text-[calc(var(--spacing)*14)] text-ink-secondary">
        还没有账号？
        <Link href="/register" className="ml-[var(--spacing-4)] font-bold text-accent hover:underline">免费注册</Link>
      </p>
    </>
  );
}
