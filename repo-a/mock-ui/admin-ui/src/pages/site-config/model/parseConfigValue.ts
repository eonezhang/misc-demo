export type ParsedConfigValue = { ok: true; value: unknown } | { ok: false; warning: string };

// 字段强校验与转换
export function parseConfigValue(key: string, rawVal: string): ParsedConfigValue {
  if (key === 'maxTagsPerArticle') {
    const num = parseInt(rawVal, 10);
    if (isNaN(num) || num < 5 || num > 10) {
      return { ok: false, warning: '每篇文章标签上限必须在 5 到 10 之间' };
    }
    return { ok: true, value: num };
  }
  if (key === 'summaryMaxLength') {
    const num = parseInt(rawVal, 10);
    if (isNaN(num) || num < 50 || num > 1000) {
      return { ok: false, warning: '摘要最大长度必须在 50 到 1000 之间' };
    }
    return { ok: true, value: num };
  }
  if (key === 'mediaAccessPrefix' || key === 'sitePublicBaseUrl') {
    if (rawVal.trim() && (!rawVal.startsWith('https://') || rawVal.endsWith('/'))) {
      return { ok: false, warning: `${key} 必须以 https:// 开头且结尾不得带有斜杠 /` };
    }
  }
  return { ok: true, value: rawVal.trim() };
}
