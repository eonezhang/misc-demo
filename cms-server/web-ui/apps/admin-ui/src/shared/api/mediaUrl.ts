// 本地开发代理转换：避免前端直接请求未信任证书的 https://localhost:8081
const DEV_MEDIA_ORIGIN = 'https://localhost:8081/uploads/';

export function normalizeMediaUrl(url: string | null | undefined): string | null {
  if (!url) return null;
  return url.startsWith(DEV_MEDIA_ORIGIN) ? url.replace(DEV_MEDIA_ORIGIN, '/uploads/') : url;
}

export function normalizeHtmlMediaUrls(html: string | null | undefined): string | null {
  if (!html) return null;
  return html.replaceAll(DEV_MEDIA_ORIGIN, '/uploads/');
}
