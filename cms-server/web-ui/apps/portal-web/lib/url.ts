/**
 * 基址规范化：去掉首尾空白与尾部斜杠。只用于拼接绝对地址。
 *
 * 返回值可能为空串，表示调用方没有可用的基址，必须省略依赖绝对地址的输出。
 */
export function withoutTrailingSlashes(value: string): string {
  return value.trim().replace(/\/+$/, "");
}
