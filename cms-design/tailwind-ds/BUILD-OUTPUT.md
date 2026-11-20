# 构建产物说明 · `dist/`

本文件放在项目根而非 `dist/` 内：`npm run build` 默认 `emptyOutDir`，写进 `dist/` 的说明会被下次构建清掉。

`dist/` 是 `npm run build` 的产物，由 Vite 6 + React 19 生成，可直接静态托管。

## 文件清单（2026-11-19 实读指纹）

| 文件 | 字节 | MD5 |
|---|---:|---|
| `dist/index.html` | 478 | `d946198b6f4049f4252b39d7cf185642` |
| `dist/assets/index-DrzMasOo.css` | 33,322 | `ab03568734753b8a053e4c5e1e082b05` |
| `dist/assets/index-CLnrKaBG.js` | 266,784 | `499b6ba50ee0bdc5e42bb69af99dc40a` |

> 文件名带内容哈希：源码一变，哈希就变。判版本请比对 MD5，不要比对行数。
> 注意：项目里的 `*.md` 也会被 Tailwind v4 的 content 扫描，新增/修改文档可能改变 CSS 产物哈希——所以文档写完要重跑 build 再回填指纹。

最近一次构建：`tsc --noEmit && vite build` exit 0、零 CSS warning。

## 部署

```bash
# 本地预览
npm run preview

# 任意静态服务器，例如
npx serve dist
```

服务端要求：

1. **SPA 回退**：所有非静态资源路径回退到 `index.html`
2. **MIME 类型**：`.css` → `text/css`、`.js` → `text/javascript`；哈希文件名不要改写
3. **无需后端**：无 API、无运行时请求；令牌与组件全部打进产物

## 验证部署是否正确

```bash
curl -I http://<host>/                              # 200, text/html
curl -I http://<host>/assets/index-DrzMasOo.css     # 200, text/css
curl -I http://<host>/assets/index-CLnrKaBG.js      # 200, text/javascript
curl -s http://<host>/assets/index-DrzMasOo.css | md5   # ab035687...
curl -s http://<host>/assets/index-CLnrKaBG.js  | md5   # 499b6ba5...
curl -I http://<host>/some/route                    # 200 且回退到 index.html
```

浏览器端自检：控制台无 error；系统深色偏好下首次访问直接显示深色且 localStorage 无 `zhijian-theme`；主题按钮按 light → dark → system 循环。

## 重新构建

```bash
cd ..
npm run typecheck    # exit 0
npm run build        # exit 0、零 warning
```

重新构建后请回填本文件的 MD5 表——**不要沿用旧指纹**。

完整的系统说明、目录职责、AI agent 规则与已知边界见 `DELIVERY.md`、`AGENTS.md`、`DESIGN.md`。
