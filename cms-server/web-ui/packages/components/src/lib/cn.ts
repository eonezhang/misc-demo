import { clsx, type ClassValue } from 'clsx'
import { twMerge } from 'tailwind-merge'

/**
 * 合并 className 的唯一入口。
 *
 * - clsx：处理条件类、数组、对象。
 * - twMerge：后写覆盖同类前置类（`px-[calc(var(--spacing)*12)] px-[calc(var(--spacing)*20)]` → `px-[calc(var(--spacing)*20)]`），
 *   让调用方传入的 className 能安全地覆盖 cva 默认值。
 *
 * 规则：任何同时含有 cva 结果与外部 className 的组件，都必须经过 cn()；
 * 组件内部不允许自己拼字符串。不要在 cn() 里写 token 名以外的魔法值。
 */
export function cn(...inputs: ClassValue[]): string {
  return twMerge(clsx(inputs))
}
