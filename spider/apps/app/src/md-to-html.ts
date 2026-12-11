import { readFile, writeFile } from 'node:fs/promises';
import path from 'node:path';
import { markdownTitle, markdownToWechatHtml } from '@spider/wechat';

// 用法：pnpm md:html <markdown 路径>
// 只做转换，不碰公众号接口：图片保持相对路径，生成的 html 可直接用浏览器打开预览
const [mdPath] = process.argv.slice(2);
if (!mdPath) throw new Error('用法：pnpm md:html <markdown 路径>');

const markdown = await readFile(mdPath, 'utf8');
const title = markdownTitle(markdown) || path.basename(mdPath, '.md');
const html = await markdownToWechatHtml(markdown, { title });

// 包一层文档结构：缺 meta charset 时浏览器会猜编码，中文容易变乱码
// 存成 .wechat.html：快照目录里已有同名 .html（原始网页），不能覆盖它
const outPath = mdPath.replace(/\.md$/i, ".wechat.html");
await writeFile(
  outPath,
  `<!doctype html>\n<html lang="zh-CN">\n<head>\n<meta charset="utf-8">\n<meta name="viewport" content="width=device-width,initial-scale=1">\n<title>${title}</title>\n</head>\n<body>\n${html}\n</body>\n</html>\n`,
);

console.log(`已生成 ${outPath}`);
console.log(`  ${html.length} 字节，图片 ${(html.match(/<img/g) ?? []).length} 张（相对路径，需和 assets/ 放一起）`);