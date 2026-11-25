import { notFound } from "next/navigation";

import { isNotFound } from "@/lib/api";

/**
 * 公开 API 的 404 映射为 Next 的 notFound()，其他失败继续抛出。
 *
 * 统一在这里处理，页面与布局不必各自重复同一个 try/catch 分支。
 */
export function rethrowAsNotFound(error: unknown): never {
  if (isNotFound(error)) {
    notFound();
  }
  throw error;
}
