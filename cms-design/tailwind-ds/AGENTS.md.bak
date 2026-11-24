# AGENTS.md — Atlas UI 仓库入口规则

> 适用对象：Claude Code / Cursor / Copilot 等 AI coding agent，以及接手本仓库的开发者。
> 本文件始终保持精简，只包含**所有任务都适用**的仓库级约定。
> 设计系统的完整规则已拆到 `DESIGN.md`，**按需加载**（见下方触发条件）。

---

## 1. 仓库概览

知间 CMS 的设计系统实现：`Tailwind CSS v4 + React 19 + Vite + TypeScript`。
设计令牌从 `../docs/design-system/tokens.json` 机械映射到 Tailwind v4 的 `@theme`，组件全部消费令牌生成的 utility 类。

```text
src/styles/      令牌层（tokens.css / theme.css / index.css）—— 组件作者只读
src/components/  组件层（primitives/ + index.ts）—— agent 可改
src/lib/cn.ts    className 合并唯一入口
src/App.tsx      组件画廊，不是产品页面
dist/            构建产物，会被 npm run build 清空（说明见 BUILD-OUTPUT.md）
```

常用命令：`npm run dev` / `npm run typecheck` / `npm run build` / `npm run preview`。
完整目录职责与构建产物说明见 `DELIVERY.md` 与 `BUILD-OUTPUT.md`。

---

## 2. 按需加载：UI / 设计任务必须读 `DESIGN.md`

`DESIGN.md` 是本仓库**设计规则的唯一权威**，包含 Token 铁律、尺寸类名陷阱、cva 写法、无障碍、主题、状态映射、禁止项清单等。

**仅当任务满足以下任一条件时，开始动手前先读 `DESIGN.md`：**

- 新增或修改组件（`src/components/` 下的任何文件）
- 编写或修改 className / 样式 / 布局 / 响应式
- 涉及设计令牌、颜色、间距、字号、圆角、阴影、断点
- 涉及深浅主题、暗色模式、主题切换
- 涉及无障碍（焦点、aria 属性、禁用/loading/错误态）
- 涉及多语言文本的 UI 容错
- 修改 `src/App.tsx` 画廊

**不需要读 `DESIGN.md` 的任务**（保持上下文轻量）：

- 修改 `package.json` / `vite.config.ts` / `tsconfig.json` 等构建配置
- 只改文档（`.md` 文件）
- 依赖安装、CI、脚本、部署配置
- 与 UI 无关的纯逻辑

> 判断原则：**只要产出会影响页面上任何一个像素或可访问性，就先加载 `DESIGN.md`。**

---

## 3. 全局约定（所有任务适用）

1. **改动前先看边界**：`src/styles/` 由设计系统专家维护，组件作者只读；需要新令牌就提需求，不在组件里绕开令牌写值。
2. **改完自检**：`npm run typecheck` 必须通过；UI 改动还需 `npm run build` 且零 CSS warning。
3. **文档即规则**：要改约定，先改对应文档（`AGENTS.md` 或 `DESIGN.md`），再改代码。
4. **指纹同步**：`dist/` 产物带内容哈希； rebuild 后若文档里记录了 MD5，需回填实测新值，不要沿用旧指纹。
