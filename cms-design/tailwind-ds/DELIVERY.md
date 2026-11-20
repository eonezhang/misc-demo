# 知间 Atlas UI · Tailwind v4 设计系统交付说明

这是一套从「知间 CMS」既有设计系统重构而来的 **Tailwind CSS v4.x + React 19 + Vite + TypeScript** 组件基座。它保留了原有品牌令牌、语义与组件约定，并把它翻译成 Tailwind v4 原生的 `@theme` 命名空间，供 AI coding agent（Claude Code / Cursor / Copilot） discovered-and-extended 一致地开发。

数值真源仍是 `../docs/design-system/tokens.json`；本项目的 `src/styles/` 只做机械映射，**不在组件里重复任何色值或尺寸**。

---

## 1. 快速开始

```bash
cd tailwind-ds
npm install          # 已验证：87 包，0 漏洞
npm run dev          # 开发服务器
npm run typecheck    # tsc --noEmit，已验证 exit 0
npm run build        # tsc + vite build，已验证 exit 0、零 CSS warning
npm run preview      # 预览构建产物
```

入口 `index.html` → `src/main.tsx` → `src/App.tsx`（组件画廊）+ `src/styles/index.css`。

`npm run build` 产物（实测指纹）：

| 文件 | 字节 | MD5 |
|---|---:|---|
| `dist/index.html` | 478 | `d946198b6f4049f4252b39d7cf185642` |
| `dist/assets/index-DrzMasOo.css` | 33,322 | `ab03568734753b8a053e4c5e1e082b05` |
| `dist/assets/index-CLnrKaBG.js` | 266,784 | `499b6ba50ee0bdc5e42bb69af99dc40a` |

服务端必需配置：SPA 回退到 `index.html`；`Content-Type` 正确设置 `.css` / `.js`；无需后端。

---

## 2. 目录结构与改动边界

```
tailwind-ds/
├── AGENTS.md                       # 入口规则（精简，所有任务先读）
├── DESIGN.md                       # 设计系统权威规则（UI 任务按需加载）
├── package.json / vite.config.ts / tsconfig.json
├── index.html
├── dist/                           # 构建产物，见 dist/README.md
└── src/
    ├── main.tsx                    # 挂载 + 引入 styles/index.css（勿重复 import 子文件）
    ├── App.tsx                     # 组件画廊：所有 variant/state 的可用性证明
    ├── styles/                     # 【令牌层 · 组件作者只读】
    │   ├── index.css               #  入口：tailwindcss → tokens → theme + 全局基线
    │   ├── tokens.css              #  @theme：primitive/semantic/scale/组件规格
    │   ├── theme.css               #  @custom-variant dark + 深色覆盖 + 系统兜底
    │   └── README.md               #  映射表与 AI 判定规则
    ├── components/
    │   ├── index.ts                # barrel export，新组件必须在此导出
    │   └── primitives/             # 【组件层 · agent 可改】
    │       ├── Button.tsx / Input.tsx / Card.tsx / StatusPill.tsx
    │       └── README.md           #  组件 API 速查
    └── lib/
        └── cn.ts                   # 唯一的 className 合并入口（clsx + tailwind-merge）
```

**跨层铁律**：组件代码只消费 `@theme` 令牌生成的 utility 类。需要新令牌时向令牌层提需求，**不得在组件里绕过令牌直接写值**。

---

## 3. AI coding agent 如何发现并使用本系统

先读第 1 份；仅当任务涉及 UI 时，再按需加载后面三份：

1. **`AGENTS.md`** —— 入口规则，始终精简：仓库概览、何时加载 `DESIGN.md` 的触发条件、全局约定。所有任务先读。
2. **`DESIGN.md`** —— 设计规则唯一权威（**仅 UI 任务加载**）。Token 铁律、尺寸类名陷阱、cva 写法、无障碍、主题、状态映射、禁止项清单。
3. **`src/styles/README.md`** —— 旧 `--ds-*` → Tailwind 类名的映射规则，以及「这个场景该用哪个令牌」的判定规则。
4. **`src/components/primitives/README.md`** —— 现有原语的 props 表与每个 variant/size 的视觉语义。

新增组件的标准流程（详见 `DESIGN.md` §5）：在 `primitives/` 建文件 → 用 cva 定义 variants → 全部样式走令牌类 → 经 `cn()` 合并 → 在 `index.ts` 导出 → 在 `App.tsx` 画廊补展示 → 同步组件 README。

**必须知道的两个坑**：

- **`p-2` = 2px，不是 Tailwind 默认的 8px**。本项目把 `--spacing` 基座设为 `1px`，让数字严格等于像素；只使用 `0/2/4/6/8/10/12/14/16/18/20/24/28/32/40/48/56/64/80/96` 这些登记档位。
- **组件高度不用数字间距类**，用 token 型 arbitrary：`h-[var(--button-height-md)]`、`px-[var(--input-padding-x)]`。字面值 arbitrary（如 `h-[36px]`）会被打回。

---

## 4. 令牌体系

三层结构机械映射到 Tailwind v4 原生命名空间，**没有 `tailwind.config.js`**：

| 层 | 内容 | Tailwind 命名空间 |
|---|---|---|
| primitive | 8 个色族（sand/slate/coral/red/green/amber/blue/pink）逐阶原值 | `--color-*` |
| semantic | 67 个语义色 + 阴影，light/dark 双值 | `--color-*`（全称路径 + 5 个高频短别名） |
| scale | 字体/字号/字重/字距/行高/间距/圆角/阴影/动效/断点/图标/z-index | `--font-*` `--text-*` `--spacing-*` `--radius-*` `--shadow-*` `--breakpoint-*` 等 |
| component | 按钮/输入/卡片/Modal 的规格 | `--button-height-*` `--input-height-*` 等（组件高度无原生类，用 var() 引用具名令牌） |

**主题机制**：`theme.css` 用 `@custom-variant dark (&:where([data-theme-resolved="dark"], [data-theme-resolved="dark"] *))` 绑定到产品既有的 HTML 属性（localStorage key `zhijian-theme`），覆盖全部 67 语义色与 6 阴影；当属性不存在时由 `html:not([data-theme-resolved])` + `prefers-color-scheme` 兜底。组件层 `dark:` 零命中——换色靠令牌自动完成。

主题是**三态**：`light` → `dark` → `system`。`system` 态清除 `data-theme-resolved` 属性与 localStorage，把控制权交还 CSS，因此系统深色的首次访问者不会被强制成浅色。

---

## 5. 组件清单

全部用 cva 管理变体，全部经 `cn()` 合并 className。

| 组件 | variant | size | 关键状态 |
|---|---|---|---|
| Button | primary / secondary / ghost / danger / link | sm 32px / md 36px / lg 40px / icon 36×36 | hover、全局焦点环、disabled（原生属性 + `opacity-.48`）、loading（`aria-busy` + 可聚焦） |
| Input | — | sm 32 / md 36 / lg 40 | default、focus（描边 + 全局环）、invalid、disabled、readonly；支持前置图标与 kbd |
| Card | elevated / flat / interactive | padding none / 16 / 20 / 24（默认 16） | interactive hover 上移 2px |
| StatusPill | neutral / success / warning / danger / info | sm 12px / md 14px | 6px 圆点随 `currentColor` |

状态 → 语义 tone 的映射只保留一份（`statusTone` 导出），业务代码不得复制。

**焦点**：`src/styles/index.css` 的全局 `:focus-visible` 统一提供 3px 实色 outline + 2px 偏移；组件不得再叠加 `ring-*` 或 `outline-none`，否则出现双环。

---

## 6. 实测验证记录

以下均由真实运行验证，不是静态推断：

- `npm install`：87 包 / 0 漏洞；`npm run typecheck` exit 0；`npm run build` exit 0、零 CSS warning
- 用 Tailwind `compile()` API 内存编译源码类名，证明 `top-1/2`、`hover:-translate-y-[var(--spacing-2)]`、`z-[var(--z-header)]`、`disabled:opacity-[var(--button-disabled-opacity)]` 均生成正确 CSS；并证明修复前的 `top-[var(--spacing-4)]/2` 完全不生成规则、`hover:-translate-y-0.5` 实得 −0.5px
- 浏览器实测生产构建：系统深色首访时 `data-theme-resolved` 为空、body 背景 `rgb(21,25,23)`；主题按钮点击循环 light → dark → system，system 态清除属性与存储
- 组件尺寸实测：按钮 h = 32/36/40px，图标按钮 36×36，min-width 88px；1440 与 390 视口无横向溢出；`pageerror` 为空

---

## 7. 已知边界

- **静态原型与 Tailwind 层的焦点态不同，是预期的**：静态原型（`docs/design-system/`）忠于产品现状，focus 用描边 + halo，halo 在 A2.2 / L-01a 已登记为装饰性债务（约 1.9:1，非焦点指示器）；Tailwind 层是新代码，服从 A2.2 最终裁决，用全局 3px 实色环 + 描边变色。两版差异不是缺陷。
- `--spacing: 1px` 是有意覆盖，依赖它保证数字类严格等于像素；若改回 Tailwind 默认 `0.25rem`，所有数字间距类会静默变成 4 倍。
- 画廊 `App.tsx` 是可用性证明页，不是产品页面；新组件进来时在此补展示，不要把它当业务模板。
