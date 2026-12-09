#!/usr/bin/env node
/**
 * 文档链接校验：检查 docs/ 与 README.md 下所有 md 内部链接。
 *
 * 两种锚点都支持：
 *   1. 显式 <a id="xxx"></a>
 *   2. 标题自动生成的 slug（GitHub 规则：小写、去标点、空格转 -）
 *
 * 用法：node tooling/scripts/check-doc-links.mjs
 * 退出码非 0 表示存在断链。
 */

import { readFileSync, existsSync, readdirSync, statSync } from 'node:fs';
import { dirname, join, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '../..');

/** GitHub 风格 slug：保留中日韩与字母数字，其余标点丢弃，空格转连字符。 */
function slugify(heading) {
  return heading
    .trim()
    .replace(/^#+\s*/, '')
    .toLowerCase()
    .replace(/[`*_~[\]()]/g, '')
    .replace(/[^\p{L}\p{N}\s-]/gu, '')
    .replace(/\s+/g, '-');
}

/** 收集一个 md 文件里所有可用锚点。 */
function collectAnchors(text) {
  const anchors = new Set();
  for (const m of text.matchAll(/<a\s+id="([^"]+)"/g)) anchors.add(m[1]);
  for (const m of text.matchAll(/^#{1,6}\s+(.+)$/gm)) anchors.add(slugify(m[1]));
  return anchors;
}

function findMarkdownFiles() {
  const out = [];
  const walk = (dir) => {
    for (const name of readdirSync(dir)) {
      if (name === 'node_modules' || name === 'dist' || name.startsWith('.')) continue;
      const p = join(dir, name);
      if (statSync(p).isDirectory()) walk(p);
      else if (name.endsWith('.md')) out.push(p);
    }
  };
  walk(join(root, 'docs'));
  const readme = join(root, 'README.md');
  if (existsSync(readme)) out.push(readme);
  return out;
}

const cache = new Map();
function anchorsOf(file) {
  if (!cache.has(file)) cache.set(file, collectAnchors(readFileSync(file, 'utf8')));
  return cache.get(file);
}

const files = findMarkdownFiles();
const problems = [];
let linkCount = 0;

for (const file of files) {
  const text = readFileSync(file, 'utf8');
  // 跳过代码块内的伪链接
  const stripped = text.replace(/```[\s\S]*?```/g, '');

  for (const m of stripped.matchAll(/\[[^\]]*\]\(([^)\s]+)\)/g)) {
    const raw = m[1];
    if (/^(https?:|mailto:|#?$)/.test(raw) && !raw.startsWith('#')) continue;
    linkCount++;

    const [target, anchor] = raw.split('#');
    const resolved = target ? resolve(dirname(file), target) : file;
    const rel = relative(root, file);

    if (target && !existsSync(resolved)) {
      problems.push({ rel, raw, reason: '目标文件不存在' });
      continue;
    }
    if (anchor && resolved.endsWith('.md')) {
      const anchors = anchorsOf(resolved);
      if (!anchors.has(anchor)) {
        problems.push({ rel, raw, reason: `锚点不存在（可用：${[...anchors].slice(0, 3).join(', ')}…）` });
      }
    }
  }
}

if (problems.length) {
  console.error(`\n发现 ${problems.length} 处断链（共检查 ${linkCount} 处内部链接）：\n`);
  for (const p of problems) console.error(`  ${p.rel}\n    -> ${p.raw}\n    ${p.reason}\n`);
  process.exit(1);
}
console.log(`全部通过：${files.length} 个文件，${linkCount} 处内部链接。`);