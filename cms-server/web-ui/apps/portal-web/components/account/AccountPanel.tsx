"use client";

import type { FormEvent } from "react";

import { Eyebrow } from "@/components/ui/Eyebrow";

function handleProfileSubmit(event: FormEvent<HTMLFormElement>): void {
  event.preventDefault();
  // TODO: 加载并保存当前读者资料，接入账号服务后补充成功与错误状态。
}

function handleLogout(): void {
  // TODO: 接入读者退出登录服务，并清理当前会话状态。
}

export function AccountPanel() {
  return (
    <div className="shell page-shell">
      <div className="grid grid-cols-1 items-start gap-[var(--spacing-48)] lg:grid-cols-[calc(var(--spacing)*280)_minmax(0,1fr)]">
        <aside className="grid gap-[var(--spacing-18)] select-none lg:sticky lg:top-[calc(var(--spacing)*96)]">
          <div className="rounded-[calc(var(--spacing)*20)] border border-border-subtle bg-surface p-[calc(var(--spacing)*26)] text-center">
            <span className="mx-auto grid size-[calc(var(--spacing)*88)] place-items-center rounded-[calc(var(--spacing)*26)] bg-aux-pink text-[calc(var(--spacing)*30)] font-bold text-aux-pink-ink shadow-sm">
              读
            </span>
            <h2 className="mt-[var(--spacing-16)] mb-[var(--spacing-4)] text-[calc(var(--spacing)*20)] font-bold text-ink">知间读者</h2>
            <p className="m-0 text-[calc(var(--spacing)*13)] text-ink-tertiary">reader@example.com</p>
          </div>
          <div className="grid grid-cols-3 gap-[var(--spacing-8)]">
            {[
              ["0", "收藏"],
              ["0", "阅读"],
              ["0", "关注"],
            ].map(([count, label]) => (
              <div key={label} className="rounded-[calc(var(--spacing)*12)] border border-border-subtle bg-surface px-[var(--spacing-6)] py-[var(--spacing-14)] text-center">
                <strong className="block text-[calc(var(--spacing)*20)] font-bold text-ink tabular-nums">{count}</strong>
                <span className="text-[calc(var(--spacing)*12)] text-ink-tertiary">{label}</span>
              </div>
            ))}
          </div>
          <button
            type="button"
            onClick={handleLogout}
            className="min-h-[var(--button-height-md)] cursor-pointer rounded-[var(--button-radius)] border border-border-subtle bg-surface px-[var(--spacing-14)] text-[calc(var(--spacing)*14)] font-semibold text-ink transition-colors hover:border-danger hover:text-danger"
          >
            退出登录
          </button>
        </aside>

        <section className="min-w-0 rounded-[calc(var(--spacing)*22)] border border-border-subtle bg-surface p-[var(--spacing-32)]">
          <div className="max-w-[calc(var(--spacing)*560)]">
            <Eyebrow>Profile</Eyebrow>
            <h1 className="mt-0 mb-[var(--spacing-8)] text-[calc(var(--spacing)*32)] font-bold text-ink">个人资料</h1>
            <p className="mt-0 mb-[var(--spacing-28)] text-[calc(var(--spacing)*14)] text-ink-tertiary">
              当前为未连接账号服务的页面结构。
            </p>
            <form onSubmit={handleProfileSubmit} noValidate>
              <div className="mb-[var(--spacing-18)]">
                <label htmlFor="accountName" className="mb-[var(--spacing-8)] block text-[calc(var(--spacing)*14)] font-semibold text-ink">昵称</label>
                <input
                  id="accountName"
                  name="name"
                  type="text"
                  autoComplete="nickname"
                  defaultValue="知间读者"
                  className="h-[var(--input-height-lg)] w-full rounded-[var(--button-radius)] border border-border-input bg-input px-[var(--input-padding-x)] text-[calc(var(--spacing)*14)] text-ink focus:border-accent"
                />
              </div>
              <div className="mb-[var(--spacing-18)]">
                <label htmlFor="accountEmail" className="mb-[var(--spacing-8)] block text-[calc(var(--spacing)*14)] font-semibold text-ink">邮箱</label>
                <input
                  id="accountEmail"
                  name="email"
                  type="email"
                  autoComplete="email"
                  defaultValue="reader@example.com"
                  className="h-[var(--input-height-lg)] w-full rounded-[var(--button-radius)] border border-border-input bg-input px-[var(--input-padding-x)] text-[calc(var(--spacing)*14)] text-ink focus:border-accent"
                />
              </div>
              <div className="mb-[var(--spacing-18)]">
                <label htmlFor="accountBio" className="mb-[var(--spacing-8)] block text-[calc(var(--spacing)*14)] font-semibold text-ink">个人简介</label>
                <textarea
                  id="accountBio"
                  name="bio"
                  rows={4}
                  placeholder="写一句关于自己的介绍"
                  className="w-full resize-y rounded-[var(--button-radius)] border border-border-input bg-input p-[var(--spacing-14)] text-[calc(var(--spacing)*14)] leading-[1.7] text-ink focus:border-accent"
                />
              </div>
              <button
                type="submit"
                className="inline-flex min-h-[var(--button-height-md)] cursor-pointer items-center justify-center rounded-[var(--button-radius)] bg-accent px-[var(--button-padding-x-md)] text-[calc(var(--spacing)*14)] font-semibold text-on-accent shadow-accent transition-colors hover:bg-accent-hover"
              >
                保存资料
              </button>
            </form>
          </div>
        </section>
      </div>
    </div>
  );
}
