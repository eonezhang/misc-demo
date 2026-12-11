import { fileURLToPath } from 'node:url';
import { httpSource, snapshotPage } from '@spider/snapshot';

// 静态页、无需登录：走纯 HTTP，比开浏览器快一个数量级
const urls = process.argv.slice(2);
if (urls.length === 0) throw new Error('用法：pnpm snapshot:http <url...>');

const outDir = fileURLToPath(new URL('../snapshots', import.meta.url));
const source = httpSource({
  // 伪装 UA，否则一些站点会返回精简版或直接 403
  headers: {
    'User-Agent':
      'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36',
    'Accept-Language': 'zh-CN,zh;q=0.9,en;q=0.8',
  },
});

for (const url of urls) {
  // 页面和图片都不需要 cookie，同一个 HTTP 来源两用
  const result = await snapshotPage({ url, source, assets: source, target: { dir: outDir } });
  console.log(`已保存 ${result.title}`);
  console.log(`  markdown: ${result.markdownPath}`);
  if (result.htmlPath) console.log(`  html:     ${result.htmlPath}`);
  console.log(`  图片: ${result.savedAssets.length} 张${failedOf(result.failedAssets)}`);
}

function failedOf(failed: { url: string; reason: string }[]): string {
  return failed.length === 0 ? '' : `，失败 ${failed.length} 张（${failed[0]!.reason}）`;
}