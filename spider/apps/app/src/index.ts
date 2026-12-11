import { launchPersistentContext } from 'cloakbrowser';
import { existsSync } from 'node:fs';
import { homedir } from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const licenseKey = process.env.CLOAKBROWSER_LICENSE_KEY;
if (!licenseKey) throw new Error('CLOAKBROWSER_LICENSE_KEY is not set (see .env.example)');

// 要访问的页面。需要登录时，登录态会留在 .profile 里，下次直接复用
const targetUrl = 'https://www.x.com';

// cookie、localStorage 都落在这个目录，就是"下次不用再登录"的全部秘密
const userDataDir = fileURLToPath(new URL('../.profile', import.meta.url));

// 登录态会过期；过期后带 --login 手动登一次（pnpm first），平时不用管
const loginMode = process.argv.includes('--login');

// 可选：http://user:pass@host:port 或 socks5h://host:port；不填走本机网络
// 换出口 IP 容易触发风控掉登录，所以写进 .env 固定住，别每次随机
const proxy = process.env.PROXY_URL || undefined;

// 配了代理就让时区/语言跟着出口 IP 走：时区和 IP 对不上是最常见的爬虫特征
// 首次会下载 ~50MB 城市库到 ~/.cloakbrowser/geoip；拿不到就跳过，否则整个启动都起不来
const geoip = Boolean(proxy) && hasGeoipDb();

const context = await launchPersistentContext({
  userDataDir,
  headless: !loginMode,
  humanize: true,
  licenseKey,
  proxy,
  geoip,
});

try {
  const page = context.pages()[0] ?? (await context.newPage());
  await page.goto(targetUrl);

  if (loginMode) {
    console.log('请在浏览器里完成登录，完成后回到终端按回车');
    await new Promise((done) => process.stdin.once('data', done));
    await page.goto(targetUrl);
  }

  // 被重定向到别的地址，通常就是被踢到登录页了
  // shortcut: 只比 origin+pathname，目标站点的正常跳转（/ 跳 /home）也会命中，规则变了就放宽
  if (!sameUrl(page.url(), targetUrl)) {
    throw new Error(`登录态无效（落到了 ${page.url()}），请先 pnpm first 登录一次`);
  }

  console.log(`已就绪：${await page.title()}`);
  // 这里接真正的抓取逻辑
} finally {
  // 必须正常关：Profile 在 close 时才落盘
  await context.close();
}

function sameUrl(actual: string, expected: string): boolean {
  const a = new URL(actual);
  const e = new URL(expected);
  return a.origin === e.origin && a.pathname === e.pathname;
}

// geoip 拿不到数据库会抛错而不是降级，启动前先看一眼
function hasGeoipDb(): boolean {
  const cacheDir = process.env.CLOAKBROWSER_CACHE_DIR ?? path.join(homedir(), '.cloakbrowser');
  const ready = existsSync(path.join(cacheDir, 'geoip', 'GeoLite2-City.mmdb'));
  if (!ready) console.warn('未找到 GeoIP 数据库，跳过 geoip（时区可能和出口 IP 不一致）');
  return ready;
}