---
version: 1.0.0
name: zhijian-atlas-design-system
description: "知间 CMS Atlas UI 设计系统权威规则与工程契约。基于温润沉静的砂纸色基底（Sand）与珊瑚朱红品牌主色（Coral Accent #B94740），融合双段式字阶阶梯与三语（中/英/日）自适应容错架构，支持浅色/深色双主题运行时自动解析与无障碍 WCAG 2.4.11 基线。"

colors:
  # 品牌核心与强调色 (Accent)
  accent: "#b94740"
  accent-hover: "#9f3a34"
  accent-subtle: "#fdf5f3"
  on-accent: "#ffffff"
  accent-dark: "#f09380"
  accent-hover-dark: "#ffab99"
  accent-subtle-dark: "rgba(240,147,128,0.12)"
  on-accent-dark: "#2a1512"

  # 画布与表面底色 (Canvas & Surfaces)
  bg-page: "#fcfbf8"
  bg-page-dark: "#151917"
  bg-surface: "#fffefa"
  bg-surface-dark: "#1e2320"
  bg-raised: "#ffffff"
  bg-raised-dark: "#262c28"
  bg-sunken: "#f7f6f1"
  bg-sunken-dark: "#171c19"
  bg-input: "#ffffff"
  bg-input-dark: "#171c19"
  bg-header: "rgba(252,251,248,0.96)"
  bg-header-dark: "rgba(21,25,23,0.94)"
  bg-mark-bar: "#fff8f2"
  bg-mark-bar-dark: "#2a1512"

  # 表面交互态 (Surface States)
  surface-hover: "rgba(255,255,255,0.6)"
  surface-hover-dark: "rgba(255,255,255,0.045)"
  surface-selected: "#f7f4ee"
  surface-selected-dark: "#242a26"
  surface-disabled: "#f1f0ec"
  surface-disabled-dark: "#232825"
  thumb-border: "rgba(41,43,42,0.05)"
  thumb-border-dark: "rgba(255,255,255,0.08)"

  # 边框与分割线 (Borders & Dividers)
  border-subtle: "#e8e6df"
  border-subtle-dark: "#343b36"
  border-strong: "#c8cdc7"
  border-strong-dark: "#4c554e"
  border-input: "#dcded9"
  border-input-dark: "#3f4841"
  border-disabled: "#e8e6df"
  border-disabled-dark: "#2c332e"
  border-focus: "#b94740"
  border-focus-dark: "#f09380"

  # 文字墨色 (Ink & Text)
  ink: "#292b2a"
  ink-dark: "#f3f4ef"
  ink-secondary: "#59625e"
  ink-secondary-dark: "#c6cec7"
  ink-tertiary: "#6d7571"
  ink-tertiary-dark: "#a7b0a9"
  ink-disabled: "#7d8681"
  ink-disabled-dark: "#7b847e"
  ink-placeholder: "#7d8681"
  ink-placeholder-dark: "#8d968f"
  ink-placeholder-strong: "#6d7571"
  ink-placeholder-strong-dark: "#a7b0a9"
  ink-inverse: "#fcfbf8"
  ink-inverse-dark: "#151917"

  # 焦点环与光晕 (Focus & Halo)
  focus-ring: "#b94740"
  focus-ring-dark: "#f09380"
  focus-halo: "rgba(185,71,64,0.32)"
  focus-halo-dark: "rgba(240,147,128,0.4)"

  # 状态语义色族 (Status Semantics)
  success: "#2f7d5b"
  success-dark: "#6fcf9f"
  success-surface: "#dff1e8"
  success-surface-dark: "#1d3a2e"
  success-ink: "#1a5740"
  success-ink-dark: "#96dcb9"
  success-border: "#b9e0cd"
  success-border-dark: "#2c5343"
  success-solid: "#2f7d5b"
  success-solid-dark: "#6fcf9f"
  on-success-solid: "#ffffff"
  on-success-solid-dark: "#16211c"

  warning: "#a06c11"
  warning-dark: "#e8b95c"
  warning-surface: "#f8e8c9"
  warning-surface-dark: "#3b321d"
  warning-ink: "#6b4306"
  warning-ink-dark: "#ecc87e"
  warning-border: "#ecdcb0"
  warning-border-dark: "#574a2a"
  warning-solid: "#a06c11"
  warning-solid-dark: "#e8b95c"
  on-warning-solid: "#ffffff"
  on-warning-solid-dark: "#211a0c"

  danger: "#b93d37"
  danger-dark: "#ff9c92"
  danger-surface: "#fbe1de"
  danger-surface-dark: "#43211e"
  danger-ink: "#9d2f2a"
  danger-ink-dark: "#ffb3aa"
  danger-border: "#f2c4be"
  danger-border-dark: "#5f312c"
  danger-solid: "#b93d37"
  danger-solid-dark: "#ff9c92"
  on-danger-solid: "#ffffff"
  on-danger-solid-dark: "#2a1512"

  info: "#2b5c87"
  info-dark: "#a8d0f5"
  info-surface: "#e6f1fb"
  info-surface-dark: "#1d2f43"
  info-ink: "#2b5c87"
  info-ink-dark: "#a8d0f5"
  info-border: "#c3ddf5"
  info-border-dark: "#2c4a68"
  info-solid: "#2b5c87"
  info-solid-dark: "#a8d0f5"
  on-info-solid: "#ffffff"
  on-info-solid-dark: "#12212f"

  # 辅助色系 (Auxiliary Tones)
  aux-mint: "#dff1e8"
  aux-mint-dark: "#1d3a2e"
  aux-mint-ink: "#245c46"
  aux-mint-ink-dark: "#a9e2c5"
  aux-apricot: "#f8e8c9"
  aux-apricot-dark: "#3b321d"
  aux-apricot-ink: "#775316"
  aux-apricot-ink-dark: "#f0d492"
  aux-blue: "#e6f1fb"
  aux-blue-dark: "#1d2f43"
  aux-blue-ink: "#2b5c87"
  aux-blue-ink-dark: "#a8d0f5"
  aux-pink: "#fbe9ef"
  aux-pink-dark: "#3a2530"
  aux-pink-ink: "#873f5c"
  aux-pink-ink-dark: "#f4b9ce"

  # 遮罩与骨架屏 (Overlay & Skeleton)
  overlay: "rgba(20,22,20,0.5)"
  overlay-dark: "rgba(0,0,0,0.62)"
  overlay-soft: "rgba(20,22,20,0.4)"
  overlay-soft-dark: "rgba(0,0,0,0.48)"
  tooltip-bg: "#292b2a"
  tooltip-bg-dark: "#3a423d"
  tooltip-ink: "#fcfbf8"
  tooltip-ink-dark: "#f3f4ef"
  skeleton-base: "#efede7"
  skeleton-base-dark: "#242a26"
  skeleton-shine: "#f8f7f3"
  skeleton-shine-dark: "#2e3531"

typography:
  fontFamily-sans: '-apple-system, BlinkMacSystemFont, "PingFang SC", "Hiragino Sans", "Hiragino Sans GB", "Yu Gothic UI", "Yu Gothic", "Microsoft YaHei", "Noto Sans SC", "Noto Sans JP", "Segoe UI", sans-serif'
  fontFamily-mono: 'ui-monospace, SFMono-Regular, Menlo, Consolas, "Liberation Mono", monospace'

  # 固定阶梯 (8 档双段式)
  text-2xs:
    fontSize: 11px
    fontWeight: 400
    lineHeight: 1
    letterSpacing: 0.08em
  text-xs:
    fontSize: 12px
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: 0
  text-sm:
    fontSize: 13px
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: 0
  text-md:
    fontSize: 14px
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: 0
  text-lg:
    fontSize: 16px
    fontWeight: 400
    lineHeight: 1.6
    letterSpacing: 0
  text-xl:
    fontSize: 20px
    fontWeight: 600
    lineHeight: 1.3
    letterSpacing: -0.02em
  text-2xl:
    fontSize: 26px
    fontWeight: 600
    lineHeight: 1.3
    letterSpacing: -0.02em
  text-3xl:
    fontSize: 34px
    fontWeight: 700
    lineHeight: 1.3
    letterSpacing: -0.02em

  # 流式标题 (Fluid clamp)
  text-fluid-hero:
    fontSize: "clamp(34px, 4.2vw, 56px)"
    lineHeight: 1.15
    letterSpacing: -0.04em
  text-fluid-1:
    fontSize: "clamp(30px, 4vw, 44px)"
    lineHeight: 1.15
    letterSpacing: -0.02em
  text-fluid-2:
    fontSize: "clamp(26px, 3vw, 34px)"
    lineHeight: 1.3
    letterSpacing: -0.02em
  text-fluid-3:
    fontSize: "clamp(20px, 2.2vw, 26px)"
    lineHeight: 1.3
    letterSpacing: -0.02em

rounded:
  xs: 6px
  sm: 8px
  md: 10px
  lg: 12px
  xl: 16px
  2xl: 22px
  3xl: 28px
  pill: 999px
  circle: 50%

spacing:
  0: 0px
  2: 2px
  4: 4px
  6: 6px
  8: 8px
  10: 10px
  12: 12px
  14: 14px
  16: 16px
  18: 18px
  20: 20px
  24: 24px
  28: 28px
  32: 32px
  40: 40px
  48: 48px
  56: 56px
  64: 64px
  80: 80px
  96: 96px

shadows:
  e0: none
  e1: "0 1px 2px rgba(41,43,42,0.05)"
  e1-dark: "0 1px 2px rgba(0,0,0,0.32)"
  e2: "0 6px 16px rgba(41,43,42,0.06)"
  e2-dark: "0 6px 16px rgba(0,0,0,0.36)"
  e3: "0 14px 38px rgba(41,43,42,0.07)"
  e3-dark: "0 14px 38px rgba(0,0,0,0.34)"
  e4: "0 24px 60px rgba(41,43,42,0.14)"
  e4-dark: "0 24px 60px rgba(0,0,0,0.48)"
  accent: "0 8px 18px rgba(185,71,64,0.18)"
  accent-dark: "0 8px 18px rgba(240,147,128,0.15)"

components:
  button-primary:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.on-accent}"
    shadow: "{shadows.accent}"
    rounded: "{rounded.md}"
    minHeight: 40px
    padding: "0 14px"
    fontWeight: 700
  button-secondary:
    backgroundColor: "{colors.bg-surface}"
    textColor: "{colors.ink}"
    borderColor: "{colors.border-subtle}"
    rounded: "{rounded.md}"
    minHeight: 40px
    padding: "0 14px"
  button-ghost:
    backgroundColor: "transparent"
    textColor: "{colors.ink-secondary}"
    rounded: "{rounded.md}"
    minHeight: 40px
    padding: "0 14px"
  button-danger:
    backgroundColor: "{colors.danger-solid}"
    textColor: "{colors.on-danger-solid}"
    rounded: "{rounded.md}"
    minHeight: 40px
    padding: "0 14px"
  button-link:
    backgroundColor: "transparent"
    textColor: "{colors.accent}"
  input-default:
    backgroundColor: "{colors.bg-input}"
    borderColor: "{colors.border-input}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    height: 40px
    paddingX: 12px
  card-elevated:
    backgroundColor: "{colors.bg-surface}"
    borderColor: "{colors.border-subtle}"
    rounded: "{rounded.xl}"
    shadow: "{shadows.e3}"
    padding: 16px
  card-flat:
    backgroundColor: "{colors.bg-surface}"
    borderColor: "{colors.border-subtle}"
    rounded: "{rounded.xl}"
    shadow: "{shadows.e1}"
    padding: 16px
  card-interactive:
    backgroundColor: "{colors.bg-surface}"
    borderColor: "{colors.border-subtle}"
    rounded: "{rounded.xl}"
    shadow: "{shadows.e1}"
    hoverTransform: "translateY(-2px)"
    padding: 16px
  status-pill:
    rounded: "{rounded.pill}"
    fontSize: 12px
    fontWeight: 700
    dotSize: 6px
---

# DESIGN.md — 知间 Atlas UI 设计系统权威规则

> **加载条件**：本文件由 `mock-ui/AGENTS.md` 按需引用。仅当任务涉及 UI / 组件 / 样式 / 设计令牌 / 主题 / 无障碍时读取；纯后端、构建、依赖、文档等非 UI 任务无需加载。  
> **适用对象**：Claude Code / Cursor / Copilot 等 AI coding agent，以及维护本仓库的开发者。
> **视觉真源**：仓库中的 `cms-design/admin.html`、`cms-design/admin.css`、`cms-design/styles.css` 是后台视觉与交互的唯一真源。布局、尺寸、文案层级、颜色语义、状态表现、响应式行为均以原型运行结果为准。
> **派生规范**：本文件、`cms-design/docs/design-system/`、`apps/theme-tokens.css` 与画廊只负责把原型固化为工程契约。若它们与原型冲突，必须先按原型修正规范，再修改 React 实现，不得反向改写原型。
> **兼容别名**：`canvas / fg / forest`、`font-serif` 与 `shared/ui/styles.ts` 的 `ui.*` 仅为历史实现兼容层。新代码必须直接使用语义 token 与 `packages/components/src/components/primitives/`，不得继续扩张旧别名或旧样式配方。

---

## 1. Overview（设计概览与品牌性格）

知间 CMS 的视觉基调是**「精密、安静、温润的书卷质感」**。设计系统拒绝廉价科技感的高饱和蓝紫光效，采用温暖沉静的米白宣纸基底与朱砂珊瑚红构成独特的文化内容管理平台体验。

* **底色与基底**：浅色模式以温润的砂纸色（`{colors.bg-page}` — `#fcfbf8`）作为全局底色，卡片容器使用稍抬升的象牙白（`{colors.bg-surface}` — `#fffefa`）；深色模式切换为内敛深沉的玄武灰绿（`{colors.bg-page-dark}` — `#151917`），提供护眼舒适的长文编辑与审核体验。
* **品牌核心电压（The Voltage）**：全站仅设单一品牌主强调色——**珊瑚朱红（Coral Accent）**（浅色 `{colors.accent}` `#b94740` / 深色 `{colors.accent-dark}` `#f09380`）。该颜色承担且仅承担所有一级 CTA 按钮、主聚焦环、核心数据 KPI 高亮与选中态标识，杜绝杂乱的多重强调。
* **文字墨色体系（Ink Spectrum）**：放弃刺眼的纯黑 `#000000`，正文采用饱满沉稳的石墨色 `{colors.ink}`（`#292b2a`），辅以次级灰色 `{colors.ink-secondary}`（`#59625e`）与标注色 `{colors.ink-tertiary}`（`#6d7571`），字级清晰分明。
* **双主题架构（Dual-Theme Engine）**：全站所有语义颜色均包含 Light / Dark 已解析对偶值。主题切换通过 `html[data-theme-resolved="dark|light"]` 触发，组件层严禁手写 `dark:` 类，样式工具类自动随底层语义变量平滑切换。
* **三语容错（CJK Internationalization）**：系统在排版与布局上全面兼容中、英、日三种语言。英文与日文在相同信息密度下长度膨胀 1.3–1.6 倍，所有控件严禁固定宽度硬截断。

### 1.1 后台应用壳契约

* **品牌**：产品名称固定为「知间」，后台徽标为 `CMS`；不得沿用 `TripCRM` 或字母 `T` 占位标。
* **结构**：左侧 248px 全高侧栏与右侧主工作区组成应用壳；侧栏包含品牌、树形导航、返回前台与当前用户信息。
* **顶栏**：主工作区顶部固定 72px，包含侧栏切换、当前站点、面包屑、全局搜索、通知、主题和账号菜单。
* **Rail / 抽屉**：宽于 980px 时支持 78px 图标 Rail；980px 及以下改为固定抽屉、遮罩和焦点归还，不得挤压主内容。
* **内容区**：默认内边距为 `34px 32px 72px`，最大宽度 1500px；页面标题使用系统无衬线，桌面上限 34px。

---

## 2. 仓库职责边界与架构契约

为保持代码整洁与跨层隔离，项目严格遵循以下工程边界：

| 文件 / 目录路径 | 责任主体 | 权限与职责定义 |
|---|---|---|
| `apps/theme-tokens.css` | 设计系统专家 | `@theme` 令牌定义、基座刻度（`--spacing: 1px`）、深浅两套值。**业务与组件作者只读，严禁修改** |
| `apps/theme.css` | 设计系统专家 | 主题激活选择器、`color-scheme` 控制、深色冷存储覆盖。**组件作者只读** |
| `src/styles/index.css` | 设计系统专家 | 全局样式入口、WCAG 焦点指示器基线、排版基准。**组件作者只读** |
| `packages/components/src/components/primitives/` | 组件库开发者 | 原子基元实现（Button、Input、Card、StatusPill）、cva 变体管理、README |
| `src/components/index.ts` | 组件库开发者 | 组件 barrel 导出通道，新基元必须在此对外导出 |
| `src/lib/cn.ts` | 基础设施 | 唯一的 className 合并与 twMerge 覆写入口 |
| `src/design-system.tsx` | 组件库开发者 | 设计系统组件画廊（可用性与三语展示证明），挂载于 `/design-system` 路由 |
| `package.json` / `vite.config.ts` / `tsconfig.json` | 工程脚手架 | 基础设施配置。保持相对导入契约，严禁随意引入非常规插件 |

**跨层铁律**：组件代码只能消费 `@theme` 令牌生成的 utility 类或 token 引用型 arbitrary value；需要新令牌时向上游规范提出，**严禁在组件内部硬编码值**。

---

## 3. Token 使用铁律与避坑指南

1. **绝对禁止硬编码颜色**：不得书写 `#b94740`、`rgb(...)`、`hsl(...)`；严禁使用字面 arbitrary value 如 `bg-[#b94740]`、`text-[rgb(41_43_42)]`。
2. **禁止硬编码尺寸覆盖令牌**：严禁书写 `h-[36px]`、`p-[14px]`、`rounded-[10px]`。
   * **允许且唯一推荐**：使用 **token 引用型 arbitrary value**：
     * `h-[var(--button-height-md)]`
     * `px-[var(--button-padding-x-md)]`
     * `p-[var(--spacing-16)]`
     * `min-w-[calc(var(--spacing)*88)]`
3. **前缀重复是符合预期的规范**：`--color-bg-surface` → `bg-surface`，`--color-border-input` → `border-border-input`。前置词是 Tailwind utility 前缀，后缀是语义 Token 名，严禁自造简写。
4. **状态色严禁挪用**：`success / warning / danger / info` 必须用于表达语义状态，分类使用辅助色 `aux-*`。严禁用 `danger` 表达"强调"，严禁用 `success` 表达"筛选通过"。
5. **深浅主题归属令牌层**：业务组件中**严禁出现 `dark:` 前缀改色**。写了 `dark:bg-...` 即属违规，代码评审直接打回。
6. **断点严格受限于 4 档**：`sm=640 / md=820 / lg=1020 / xl=1180`，源自 `--breakpoint-*`。严禁自带 `min-[900px]:` 等任意断点。

### 3.1 尺寸刻度迁移陷阱（必读）

本项目为了保证像素级精密控制，将 Tailwind 根基座定义为 `--spacing: 1px`，并重写了 `--spacing-N`：**任何数字 N 都严格等于 N px**：

| 你直觉以为的 Tailwind | 实际解析结果 | 正确标准写法 |
|---|---|---|
| `h-8` = 32px | **8px** | `h-[var(--button-height-sm)]` |
| `h-10` = 40px | **10px** | `h-[var(--button-height-lg)]` |
| `p-4` = 16px | **4px** | `p-[var(--spacing-16)]` |
| `pl-10` = 40px | **10px** | `pl-[var(--spacing-40)]` |

> [!CAUTION]
> 组件中不写任何无包裹的数字 spacing 类，一律显式使用 `var(--spacing-N)` 或 `var(--button-height-*)`！对于 88px 这类无具名档位的值，使用 `calc(var(--spacing)*88)`。

---

## 4. 色彩系统（Color System）

### 4.1 核心语义映射表

| 用途 | Light 值 | Dark 值 | 对应 Tailwind 令牌类 |
|---|---|---|---|
| **页面底色 (Page)** | `#fcfbf8` | `#151917` | `bg-page`（或 `bg-bg-page`） |
| **卡片/容器面 (Surface)** | `#fffefa` | `#1e2320` | `bg-surface`（或 `bg-bg-surface`） |
| **浮起表面 (Raised)** | `#ffffff` | `#262c28` | `bg-raised` |
| **凹陷表面 (Sunken)** | `#f7f6f1` | `#171c19` | `bg-sunken` |
| **输入框底色 (Input)** | `#ffffff` | `#171c19` | `bg-input` |
| **品牌主色 (Accent)** | `#b94740` | `#f09380` | `bg-accent` / `text-accent` |
| **主色悬停 (Hover)** | `#9f3a34` | `#ffab99` | `hover:bg-accent-hover` |
| **反白主色文字** | `#ffffff` | `#2a1512` | `text-on-accent` |
| **主文字墨色 (Ink)** | `#292b2a` | `#f3f4ef` | `text-ink` |
| **次级说明文字** | `#59625e` | `#c6cec7` | `text-ink-secondary` |
| **弱化辅助文字** | `#6d7571` | `#a7b0a9` | `text-ink-tertiary` |
| **禁用态文字** | `#7d8681` | `#7b847e` | `text-ink-disabled` |
| **标准弱边框** | `#e8e6df` | `#343b36` | `border-border-subtle` |
| **强调强边框** | `#c8cdc7` | `#4c554e` | `border-border-strong` |
| **输入框边框** | `#dcded9` | `#3f4841` | `border-border-input` |
| **输入框聚焦描边** | `#b94740` | `#f09380` | `border-border-focus` |

### 4.2 状态语义唯一映射表（Status → Tone）

映射表逻辑统一定义在 `StatusPill.tsx` 的 `statusTone` 导出中，**禁止在业务代码中散落重新定义**：

| 实体状态 (Status) | 语义色调 (Tone) | 表面底色与文字类组合 |
|---|---|---|
| `published` / `approved` / `active` | `success` | `bg-success-surface text-success-ink` |
| `pending` / `reviewing` | `info` | `bg-info-surface text-info-ink` |
| `draft` | `warning` | `bg-warning-surface text-warning-ink` |
| `rejected` / `spam` | `danger` | `bg-danger-surface text-danger-ink` |
| `inactive` | `neutral` | `bg-sunken text-ink-secondary` |

---

## 5. 排版层级（Typography Hierarchy）

### 5.1 字体栈契约
```css
--font-sans: -apple-system, BlinkMacSystemFont, "PingFang SC", "Hiragino Sans",
  "Hiragino Sans GB", "Yu Gothic UI", "Yu Gothic", "Microsoft YaHei",
  "Noto Sans SC", "Noto Sans JP", "Segoe UI", sans-serif;
```
* **多语言保障**：在 `PingFang SC` 后紧跟 `Hiragino Sans` / `Yu Gothic`，确保 macOS 与 Windows 在日文环境优先匹配高质量和文字形，同时中文渲染次序保持不变。
* **字重折叠规避**：系统仅使用 `regular(400)`、`medium(550)`、`semibold(700)`、`display(800)` 4 档。Windows 上 `Microsoft YaHei` 会将 550–750 折叠为单一 Bold，因此在强调位置一律选用 `font-semibold`（700），避免视觉信号失效。

### 5.2 字号阶梯与应用场景

| 档位 | 字号 / 行高 | 对应类名 | 规范使用场景 |
|---|---|---|---|
| **2xs** | 11px / 1.0 | `text-2xs` | 角标、图表数值微标、最小阅读底线，**严禁用于正文** |
| **xs** | 12px / 1.5 | `text-xs` | Tag、StatusPill、表单提示（help/error）、键盘提示 kbd |
| **sm** | 13px / 1.5 | `text-sm` | 后台管理端正文基准、数据表格单元格、sm 尺寸按钮 |
| **md** | 14px / 1.5 | `text-md` | 控件默认字号（Button/Input md）、卡片摘要、表单 Label |
| **lg** | 16px / 1.6 | `text-lg` | 前台长文正文基准、lg 尺寸控件、小区块 h3 |
| **xl** | 20px / 1.3 | `text-xl` | 统计 KPI 数字、卡片标题 h3 |
| **2xl** | 26px / 1.3 | `text-2xl` | 页面二级区块标题 h2、抽屉标题 |
| **3xl** | 34px / 1.3 | `text-3xl` | 页面一级标题 h1 |

---

## 6. 组件设计与工程规范（Components & Engineering）

### 6.1 cva 变体引擎与 `cn()`
* 所有组件变体均通过 `cva(base, { variants, defaultVariants })` 统一构建。
* **禁止三元拼接**：严禁在 JSX 内手写 `variant === 'danger' ? '...' : '...'`，也不得堆砌数十个条件判断。
* **类名合并**：使用 `cn = twMerge(clsx(...))`，确保调用方传入的 `className` 可以安全覆盖默认样式。

### 6.2 Button 基元 (`packages/components/src/components/primitives/Button.tsx`)
* **变体**：`primary`（每屏最多 1 个）、`secondary`（次要/取消）、`ghost`（工具条/图标动作）、`danger`（破坏性操作）、`link`（纯文本外链）。
* **尺寸档位**：
  * `sm`: 原型后台紧凑按钮，高度 38px (`min-h-[var(--button-height-sm)]`)，内距 14px，字号 `text-sm`
  * `md`: 顶栏与常规控件，高度 40px (`min-h-[var(--button-height-md)]`)，内距 14px，字号 `text-md`
  * `lg`: 表单提交与完整按钮，高度 44px (`min-h-[var(--button-height-lg)]`)，内距 18px，字号 `text-md`
  * `icon`: 正方形 40×40px (`size-[var(--button-height-md)]`)
* **禁用与 Loading 铁律**：
  * **禁用态**：使用原生 `disabled` 属性 + `opacity-[var(--button-disabled-opacity)]`（0.48），**不改背景色**（遵循规范 B1）。
  * **加载态**：`loading` 触发 spinner 动画，使用 `aria-busy` + `aria-disabled` 阻止交互，**严禁使用原生 disabled**（防止焦点脱出 Tab 序列导致读屏器丢失上下文）。

### 6.3 Input 基元 (`packages/components/src/components/primitives/Input.tsx`)
* **尺寸档位**：`sm`(32px)、`md`(36px)、`lg`(40px)，横向内距统一为 `px-[var(--input-padding-x)]`（12px）。
* **状态表达**：
  * `default`: `bg-input border-border-input text-ink`
  * `focus`: 描边转 `border-border-focus`，焦点环由全局基线 `:focus-visible` 统一提供
  * `invalid`: 描边转 `border-danger`，带 `aria-invalid`，错误文本由外部渲染，组件自身不合成错误文案

### 6.4 Card 基元 (`packages/components/src/components/primitives/Card.tsx`)
* **变体**：`elevated`（默认阴影 `shadow-e3`）、`flat`（内嵌面板 `shadow-e1`）、`interactive`（悬浮可交互）。
* **呼吸感禁令**：`interactive` 悬停时仅做 `translateY(-2px)` 微移，**严禁动态修改阴影（如在 hover 时强升 e4）**。防止列表翻页或一屏多卡时引发大面积重绘与闪烁。

### 6.5 StatusPill 基元 (`packages/components/src/components/primitives/StatusPill.tsx`)
* **结构**：圆角 `rounded-pill` + `before:` 伪元素 6px 正圆圆点（`currentColor`）。
* **容错机制**：文字强制 `whitespace-nowrap`，超长时采用缩写配合原生 `title` 属性提示，严禁换行破坏行高。

---

## 7. Do's and Don'ts（规范红线清单）

| 规则维度 | 正确做法 (DO) | 严禁做法 (DON'T) |
|---|---|---|
| **色彩引用** | 使用 `bg-surface`、`text-ink`、`bg-accent` | 严禁书写 `#b94740`、`bg-[#... ]`、`text-black` |
| **深色适配** | 信任语义令牌，自动跟随 `html[data-theme-resolved]` | 严禁在组件代码中书写 `dark:bg-...` 或 `dark:text-...` |
| **尺寸与间距** | 使用 `h-[var(--button-height-md)]`、`p-[var(--spacing-16)]` | 严禁书写 `h-[36px]`、`p-4`（本项目 p-4 为 4px） |
| **焦点指示器** | 信任全局基线 `:focus-visible`（3px accent 环 + 2px 偏移） | 严禁写 `outline-none`，严禁在组件中写 `focus-visible:ring-*` |
| **无障碍标签** | 纯装饰图标添加 `aria-hidden="true"`，图标按钮必须添加 `aria-label` | 严禁裸露无无障碍说明的 SVG 动作按钮 |
| **变体管理** | 使用 `cva()` 定义标准变体与尺寸 | 严禁手写嵌套三元运算符或多重字符串拼接 |
| **导入约定** | 遵循 FSD 分层与相对路径（如 `../../lib/cn`） | 严禁混用 `@/` 别名导致 TS 检查与 FSD 隔离失效 |

---

## 8. 响应式与多语种容错（Responsive & Internationalization）

### 8.1 断点标准
* `sm`: `640px` — 小屏操作区换行，评论与表单纵向重排。
* `md`: `760px` — 文章管理表格切换为卡片，媒体选择器接近全屏。
* `lg`: `980px` — 侧栏在此以下变为移动抽屉；在此以上支持 78px Rail。
* `xl`: `1180px` — 完整桌面布局；统计区恢复 4 列，图表恢复双栏，侧栏使用 248px。

### 8.2 三语容错法则
* **弹性容器**：含文本的按钮与卡片必须声明 `min-w-*` 而非固定 `w-[Npx]`。
* **禁止关键文本截断**：按钮标签、当前面包屑项、关键操作项**严禁使用 `truncate` 或 `text-ellipsis`**。
* **触控目标下限**：即使在 `sm` 尺寸下，按钮有效触控区域必须保持至少 32px，外围保留间距满足 WCAG 2.5.8（≥24px 下限）。

---

## 9. 迭代指引与提交前检查单（Iteration Guide & Checklist）

### 9.1 新增/扩展组件标准流程
1. **先查规范**：核对 `../docs/design-system/DESIGN-SYSTEM.md` 中对应基元定义，严禁另起炉灶。
2. **编写代码**：在 `packages/components/src/components/primitives/Xxx.tsx` 中编写 cva、Props 接口与组件实现。
3. **统一导出**：在 `src/components/index.ts` 导出组件、变体及 TypeScript 类型。
4. **补充文档**：在 `packages/components/src/components/primitives/README.md` 中更新 Props 表格与使用示例。
5. **挂载画廊**：在 `src/design-system.tsx` 添加对应的展示 `Section`，至少包含一条中/英/日三语文案对比。
6. **运行自检**：在项目根目录运行检查命令并确保 0 报错：
   ```bash
   pnpm run build  # 执行 tsc -b && vite build
   ```

### 9.2 提交前自查清单 (Pre-flight Checklist)
- [ ] 没有 hex、rgb、hsl 字面值，没有 `bg-[#...]`，尺寸采用 Token 引用型写法。
- [ ] 没有在组件内书写 `dark:` 变体类。
- [ ] 变体完全收敛在 `cva` 内部，无凌乱三元拼接。
- [ ] 没有组件级自定义焦点环或 `outline-none`。
- [ ] 图标自带 `aria-hidden`，图标按钮均提供 `aria-label`。
- [ ] 导入使用规范相对路径，无未经配置的路径别名。
- [ ] 组件已在 `src/components/index.ts` barrel 导出，并在 `/design-system` 画廊中展示。
- [ ] `pnpm run build` 构建与类型检查 100% 通过。
