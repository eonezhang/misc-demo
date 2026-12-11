import { launchPersistentContext } from 'cloakbrowser';
import { fileURLToPath } from 'node:url';
import { browserAssets, browserSource, snapshotPage } from '@spider/snapshot';

const licenseKey = process.env.CLOAKBROWSER_LICENSE_KEY;
if (!licenseKey) throw new Error('CLOAKBROWSER_LICENSE_KEY is not set (see .env.example)');

// 用法：pnpm snapshot:browser <url> [cssSelector]
// 给了 selector 就只存那块内容（如公众号正文 #js_content），不给就是整页
// 正文不是懒加载的站点用 SCROLL=0 关掉滚动，能省十几秒
const [url, selector] = process.argv.slice(2);
if (!url) throw new Error('用法：pnpm snapshot:browser <url> [cssSelector]');

// 和 index.ts 用同一个 profile，登录态直接复用；没有就先 pnpm first 登一次
const userDataDir = fileURLToPath(new URL('../.profile', import.meta.url));
const outDir = fileURLToPath(new URL('../snapshots', import.meta.url));

const context = await launchPersistentContext({
  userDataDir,
  headless: true,
  humanize: true,
  licenseKey,
//   proxy: process.env.PROXY_URL || undefined,
});

try {
  const source = browserSource(context, {
    waitUntil: 'networkidle', // 懒加载页面要等图片请求发完
    // SCROLL=0 关滚动：图片本来就在 src 里时没必要逐屏滚（省下的是滚动本身）
    scroll: process.env.SCROLL === '0' ? false : undefined,
    // 只取指定元素：整页会带一堆导航、二维码、推广位
    extract: selector
      ? (page) => page.evaluate((sel) => document.querySelector(sel)?.innerHTML ?? '', selector)
      : undefined,
  });
  // 图片走浏览器上下文：登录后才可见的图片同样需要 cookie
  const images = browserAssets(context.request);

  const result = await snapshotPage({ url, source, assets: images, target: { dir: outDir } });
  console.log(`已保存 ${result.title}`);
  console.log(`  markdown: ${result.markdownPath}`);
  if (result.htmlPath) console.log(`  html:     ${result.htmlPath}`);
  console.log(`  图片: ${result.savedAssets.length} 张${failedOf(result.failedAssets)}`);
} finally {
  // profile 在 close 时才落盘
  await context.close();
}

function failedOf(failed: { url: string; reason: string }[]): string {
  return failed.length === 0 ? '' : `，失败 ${failed.length} 张（${failed[0]!.reason}）`;
}