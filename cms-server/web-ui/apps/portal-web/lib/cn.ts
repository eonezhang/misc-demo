import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

/**
 * 合并 className 的唯一入口：clsx 处理条件类，twMerge 让后写类覆盖同类前置类。
 * 任何同时含有 cva 结果与外部 className 的组件都必须经过 cn()。
 */
export function cn(...inputs: ClassValue[]): string {
  return twMerge(clsx(inputs));
}
