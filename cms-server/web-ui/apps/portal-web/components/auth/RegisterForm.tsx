"use client";

import type { FormEvent } from "react";
import Link from "next/link";

function handleSendVerificationCode(): void {
  // TODO: 接入验证码发送服务与倒计时状态。
}

function handleRegisterSubmit(event: FormEvent<HTMLFormElement>): void {
  event.preventDefault();
  // TODO: 校验注册字段，并接入读者账号创建服务。
}

export function RegisterForm() {
  return (
    <>
      <h2 className="mt-0 mb-[var(--spacing-6)] text-[calc(var(--spacing)*26)] font-bold text-ink">创建账号</h2>
      <p className="mt-0 mb-[var(--spacing-28)] text-[calc(var(--spacing)*14)] text-ink-tertiary">
        只需几步，便可开始你的阅读旅程
      </p>
      <form onSubmit={handleRegisterSubmit} noValidate>
        <div className="mb-[var(--spacing-18)]">
          <label htmlFor="registerAccount" className="mb-[var(--spacing-8)] block text-[calc(var(--spacing)*14)] font-semibold text-ink">
            手机号或邮箱
          </label>
          <input
            id="registerAccount"
            name="account"
            type="text"
            autoComplete="username"
            placeholder="请输入手机号或邮箱"
            className="h-[var(--input-height-lg)] w-full rounded-[var(--button-radius)] border border-border-input bg-input px-[var(--input-padding-x)] text-[calc(var(--spacing)*14)] text-ink placeholder:text-ink-placeholder focus:border-accent"
          />
        </div>
        <div className="mb-[var(--spacing-18)]">
          <label htmlFor="registerCode" className="mb-[var(--spacing-8)] block text-[calc(var(--spacing)*14)] font-semibold text-ink">
            验证码
          </label>
          <div className="flex gap-[var(--spacing-8)]">
            <input
              id="registerCode"
              name="code"
              type="text"
              inputMode="numeric"
              placeholder="请输入验证码"
              className="h-[var(--input-height-lg)] min-w-0 flex-1 rounded-[var(--button-radius)] border border-border-input bg-input px-[var(--input-padding-x)] text-[calc(var(--spacing)*14)] text-ink placeholder:text-ink-placeholder focus:border-accent"
            />
            <button
              type="button"
              onClick={handleSendVerificationCode}
              className="w-[calc(var(--spacing)*116)] shrink-0 cursor-pointer rounded-[var(--button-radius)] border border-border-subtle bg-surface px-[var(--spacing-10)] text-[calc(var(--spacing)*13)] font-semibold text-ink transition-colors hover:border-border-strong hover:bg-input"
            >
              获取验证码
            </button>
          </div>
        </div>
        <div className="mb-[var(--spacing-18)]">
          <label htmlFor="registerPassword" className="mb-[var(--spacing-8)] block text-[calc(var(--spacing)*14)] font-semibold text-ink">
            设置密码
          </label>
          <input
            id="registerPassword"
            name="password"
            type="password"
            autoComplete="new-password"
            placeholder="至少 8 位，包含字母和数字"
            className="h-[var(--input-height-lg)] w-full rounded-[var(--button-radius)] border border-border-input bg-input px-[var(--input-padding-x)] text-[calc(var(--spacing)*14)] text-ink placeholder:text-ink-placeholder focus:border-accent"
          />
        </div>
        <div className="mb-[var(--spacing-18)]">
          <label htmlFor="registerConfirm" className="mb-[var(--spacing-8)] block text-[calc(var(--spacing)*14)] font-semibold text-ink">
            确认密码
          </label>
          <input
            id="registerConfirm"
            name="confirmPassword"
            type="password"
            autoComplete="new-password"
            placeholder="再次输入密码"
            className="h-[var(--input-height-lg)] w-full rounded-[var(--button-radius)] border border-border-input bg-input px-[var(--input-padding-x)] text-[calc(var(--spacing)*14)] text-ink placeholder:text-ink-placeholder focus:border-accent"
          />
        </div>
        <label className="mt-[var(--spacing-4)] mb-[var(--spacing-20)] flex cursor-pointer items-start gap-[calc(var(--spacing)*9)] text-[calc(var(--spacing)*13)] text-ink-secondary select-none">
          <input type="checkbox" name="acceptedTerms" className="mt-[var(--spacing-2)] size-[calc(var(--spacing)*17)] shrink-0 accent-accent" />
          <span>我已阅读并同意用户协议和隐私政策</span>
        </label>
        <button
          type="submit"
          className="mt-[var(--spacing-4)] inline-flex min-h-[var(--button-height-md)] w-full cursor-pointer items-center justify-center rounded-[var(--button-radius)] bg-accent text-[calc(var(--spacing)*14)] font-semibold text-on-accent shadow-accent transition-colors hover:bg-accent-hover"
        >
          创建账号
        </button>
      </form>
      <p className="mt-[var(--spacing-24)] text-center text-[calc(var(--spacing)*14)] text-ink-secondary">
        已有账号？
        <Link href="/login" className="ml-[var(--spacing-4)] font-bold text-accent hover:underline">去登录</Link>
      </p>
    </>
  );
}
