/**
 * 文本判空：只含空白的值等同于缺失。
 *
 * 公开 API 的字符串字段可能是空串或纯空白，展示与 SEO 输出都按"没有值"处理。
 */
export function nonBlank(value: string | null | undefined): string | null {
  const text = value?.trim();
  return text ? text : null;
}
