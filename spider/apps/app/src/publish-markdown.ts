import { readFile } from 'node:fs/promises';
import path from 'node:path';
import {
  WechatClient,
  markdownToWechatHtml,
  markdownTitle,
} from '@spider/wechat';

const appId = process.env.WECHAT_APP_ID;
const appSecret = process.env.WECHAT_APP_SECRET;
if (!appId || !appSecret) throw new Error('WECHAT_APP_ID / WECHAT_APP_SECRET 未设置（见 .env.example）');

// 用法：pnpm publish:md <markdown 路径>
const [mdPath] = process.argv.slice(2);
if (!mdPath) throw new Error('用法：pnpm publish:md <markdown 路径>');

const wechat = new WechatClient({ appId, appSecret });
const markdown = await readFile(mdPath, 'utf8');
const baseDir = path.dirname(mdPath);
const title = markdownTitle(markdown) || path.basename(mdPath, '.md');

// 图片相对 markdown 目录；本地文件读出来传到微信图床，正文里换成返回的地址。
// 同一张图可能出现多次，按源地址缓存，避免重复上传占配额。
const uploaded = new Map<string, string>();
const resolveImage = async (src: string): Promise<string> => {
  const cached = uploaded.get(src);
  if (cached) return cached;

  // 已经是公网地址的就原样用，只有相对路径才需要上传
  if (/^https?:/i.test(src)) return src;

  const bytes = await readFile(path.resolve(baseDir, src));
  const contentType = src.toLowerCase().endsWith('.png') ? 'image/png' : 'image/jpeg';
  const url = await wechat.uploadContentImage(new Uint8Array(bytes), contentType);
  uploaded.set(src, url);
  return url;
};

const html = await markdownToWechatHtml(markdown, { title, resolveImage });

// 封面必须是永久素材：取第一张已上传的图，没有就报错（草稿接口不给空封面）
const [coverUrl] = uploaded.values();
if (!coverUrl) throw new Error('正文里没有可当封面的图片，请在 markdown 里放一张');
const cover = await wechat.downloadImage(coverUrl);
const thumbMediaId = await wechat.uploadCoverMaterial(cover, 'image/png');

const mediaId = await wechat.createDraft({ title, html, thumbMediaId });
console.log(`草稿已创建：${title}`);
console.log(`  media_id: ${mediaId}`);
console.log(`  图片: ${uploaded.size} 张`);
console.log('  下一步：到公众号后台预览，确认无误再群发');