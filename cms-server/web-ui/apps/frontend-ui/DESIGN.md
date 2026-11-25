---
version: 1.1.0
name: zhijian-atlas-design-system
description: "知间 CMS Atlas UI 设计系统权威工程契约。以工作区 cms-design/index.html 与 cms-design/styles.css 为视觉真源，映射温润砂纸色基底、珊瑚朱红品牌色、原型排版、控件尺寸、三语容错与浅深双主题。"

visual-source-of-truth:
  markup: "cms-design/index.html"
  styles: "cms-design/styles.css"
  conflict-order:
    - "cms-design prototype"
    - "frontend-ui/DESIGN.md"
    - "implementation utilities"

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
  ink-placeholder: "#a2aaa6"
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
  fontFamily-sans: '-apple-system, BlinkMacSystemFont, "PingFang SC", "Microsoft YaHei", sans-serif'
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

  # 流式标题 (Fluid clamp；取值与 cms-design 原型一致)
  text-fluid-hero:
    fontSize: "clamp(36px, 4.2vw, 56px)"
    lineHeight: 1.13
    letterSpacing: -0.055em
  text-fluid-hero-mobile:
    fontSize: "clamp(35px, 8vw, 48px)"
    lineHeight: 1.13
    letterSpacing: -0.055em
  text-fluid-1:
    fontSize: "clamp(32px, 3.6vw, 46px)"
    lineHeight: 1.2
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
    rounded: 11px
    minHeight: 44px
    padding: "0 18px"
    fontWeight: 700
  button-secondary:
    backgroundColor: "{colors.bg-surface}"
    textColor: "{colors.ink}"
    borderColor: "{colors.border-subtle}"
    rounded: 11px
    minHeight: 44px
    padding: "0 18px"
  button-ghost:
    backgroundColor: "transparent"
    textColor: "{colors.ink-secondary}"
    rounded: 11px
    minHeight: 44px
    padding: "0 18px"
  button-danger:
    backgroundColor: "{colors.danger-solid}"
    textColor: "{colors.on-danger-solid}"
    rounded: 11px
    minHeight: 44px
    padding: "0 18px"
  button-link:
    backgroundColor: "transparent"
    textColor: "{colors.accent}"
  input-default:
    backgroundColor: "{colors.bg-input}"
    borderColor: "{colors.border-input}"
    textColor: "{colors.ink}"
    rounded: 11px
    height: 48px
    paddingX: 14px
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

> **加载条件**：本文件由 `web-ui/AGENTS.md` 按需引用。仅当任务涉及 UI / 组件 / 样式 / 设计令牌 / 主题 / 无障碍时读取；纯后端、构建、依赖、文档等非 UI 任务无需加载。
> **适用对象**：Claude Code / Cursor / Copilot 等 AI coding agent，以及维护本仓库的开发者。
> **权威链**：视觉冲突先以 `cms-design/index.html` 与 `cms-design/styles.css` 为准；本文件将视觉结果转成前端工程契约；实现类名与组件只能消费该契约，不得反向定义视觉。
> **语义上游**：`../docs/design-system/DESIGN-SYSTEM.md`、`../docs/design-system/tokens.json`、`../docs/design-system/design-tokens.css` 仍提供可复用的语义和状态色；若与原型视觉冲突，先校准本文件再同步实现。

---

## 1. Overview（设计概览与品牌性格）

知间 CMS 的视觉基调是**「精密、安静、温润的书卷质感」**。设计系统拒绝廉价科技感的高饱和蓝紫光效，采用温暖沉静的米白宣纸基底与朱砂珊瑚红构成独特的文化内容管理平台体验。

* **底色与基底**：浅色模式以温润的砂纸色（`{colors.bg-page}` — `#fcfbf8`）作为全局底色，卡片容器使用稍抬升的象牙白（`{colors.bg-surface}` — `#fffefa`）；深色模式切换为内敛深沉的玄武灰绿（`{colors.bg-page-dark}` — `#151917`），提供护眼舒适的长文编辑与审核体验。
* **品牌核心电压（The Voltage）**：全站仅设单一品牌主强调色——**珊瑚朱红（Coral Accent）**（浅色 `{colors.accent}` `#b94740` / 深色 `{colors.accent-dark}` `#f09380`）。该颜色承担且仅承担所有一级 CTA 按钮、主聚焦环、核心数据 KPI 高亮与选中态标识，杜绝杂乱的多重强调。
* **文字墨色体系（Ink Spectrum）**：放弃刺眼的纯黑 `#000000`，正文采用饱满沉稳的石墨色 `{colors.ink}`（`#292b2a`），辅以次级灰色 `{colors.ink-secondary}`（`#59625e`）与标注色 `{colors.ink-tertiary}`（`#6d7571`），字级清晰分明。
* **双主题架构（Dual-Theme Engine）**：全站所有语义颜色均包含 Light / Dark 已解析对偶值。主题切换通过 `html[data-theme-resolved="dark|light"]` 触发，组件层严禁手写 `dark:` 类，样式工具类自动随底层语义变量平滑切换。
* **三语容错（CJK Internationalization）**：系统在排版与布局上全面兼容中、英、日三种语言。英文与日文在相同信息密度下长度膨胀 1.3–1.6 倍，所有控件严禁固定宽度硬截断。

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
| `pending` | `warning` | `bg-warning-surface text-warning-ink` |
| `reviewing` | `info` | `bg-info-surface text-info-ink` |
| `rejected` / `spam` | `danger` | `bg-danger-surface text-danger-ink` |
| `draft` / `inactive` | `neutral` | `bg-sunken text-ink-secondary` |

---

## 5. 排版层级（Typography Hierarchy）

### 5.1 字体栈契约
```css
--font-sans: -apple-system, BlinkMacSystemFont, "PingFang SC", "Microsoft YaHei", sans-serif;
```
* **中文优先保障**：采用操作系统原生高质量中文界面字体。macOS / iOS 优先使用 `PingFang SC`（苹方），Windows 优先使用 `Microsoft YaHei`（微软雅黑），保持字形笔画与原型 100% 一致。
* **字重折叠规避**：系统仅使用 `regular(400)`、`medium(550)`、`semibold(700)`、`display(800)` 4 档。Windows 上 `Microsoft YaHei` 会将 550–750 折叠为单一 Bold，因此在强调位置一律选用 `font-semibold`（700），避免视觉信号失效。

### 5.2 字号阶梯与应用场景

| 档位 | 字号 / 行高 | 对应类名 | 规范使用场景 |
|---|---|---|---|
| **2xs** | 11px / 1.0 | `text-2xs` | 角标、图表数值微标、最小阅读底线，**严禁用于正文** |
| **xs** | 12px / 1.5 | `text-xs` | Tag、StatusPill、表单提示（help/error）、键盘提示 kbd |
| **sm** | 13px / 1.5 | `text-sm` | 后台管理端正文基准、数据表格单元格、sm 尺寸按钮 |
| **md** | 14px / 1.5 | `text-md` | 控件默认字号（Button/Input md）、卡片摘要、表单 Label |
| **lg** | 16px / 1.6 | `text-lg` | 前台全局正文、长文正文、lg 尺寸控件、小区块 h3 |
| **xl** | 20px / 1.3 | `text-xl` | 统计 KPI 数字、卡片标题 h3 |
| **2xl** | 26px / 1.3 | `text-2xl` | 抽屉标题、认证卡标题 |
| **3xl** | 34px / 1.3 | `text-3xl` | 常规页面一级标题、移动端 Hero 下限 |
| **section** | 28px / 1.3 | `text-section` | 首页与各页面区块 h2，等价原型 `.section-head h2` |
| **hero** | clamp 36–56px / 1.13 | `text-fluid-hero` | 首页 Hero，桌面最大 56px、字距 `-0.055em` |
| **hero-mobile** | clamp 35–48px / 1.13 | `text-fluid-hero-mobile` | 首页 Hero 在 820px 以下使用 |

---

## 6. 组件设计与工程规范（Components & Engineering）

### 6.1 cva 变体引擎与 `cn()`
* 所有组件变体均通过 `cva(base, { variants, defaultVariants })` 统一构建。
* **禁止三元拼接**：严禁在 JSX 内手写 `variant === 'danger' ? '...' : '...'`，也不得堆砌数十个条件判断。
* **类名合并**：使用 `cn = twMerge(clsx(...))`，确保调用方传入的 `className` 可以安全覆盖默认样式。

### 6.2 Button 基元 (`packages/components/src/components/primitives/Button.tsx`)
* **变体**：`primary`（每屏最多 1 个）、`secondary`（次要/取消）、`ghost`（工具条/图标动作）、`danger`（破坏性操作）、`link`（纯文本外链）。
* **尺寸档位（原型真值）**：
  * `sm`: 高度 38px (`min-h-[var(--button-height-sm)]`)，内距 14px，字号 `text-sm`
  * `md`: 高度 44px (`min-h-[var(--button-height-md)]`)，内距 18px，字号 `text-md`
  * `lg`: 高度 48px (`min-h-[var(--button-height-lg)]`)，内距 20px，字号 `text-md`
  * `icon`: 正方形 40×40px (`size-[var(--button-size-icon)]`)
* **禁用与 Loading 铁律**：
  * **禁用态**：使用原生 `disabled` 属性 + `opacity-[var(--button-disabled-opacity)]`（0.48），**不改背景色**（遵循规范 B1）。
  * **加载态**：`loading` 触发 spinner 动画，使用 `aria-busy` + `aria-disabled` 阻止交互，**严禁使用原生 disabled**（防止焦点脱出 Tab 序列导致读屏器丢失上下文）。

### 6.3 Input 基元 (`packages/components/src/components/primitives/Input.tsx`)
* **尺寸档位（原型真值）**：`sm`(36px)、`md`(46px)、`lg`(48px)，表单横向内距统一为 `px-[var(--input-padding-x)]`（14px）。
* **状态表达**：
  * `default`: `bg-input border-border-input text-ink`
  * `focus`: 描边转 `border-border-focus`，键盘焦点仍由全局基线 `:focus-visible` 统一提供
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
| **尺寸与间距** | 使用 `h-[var(--button-height-md)]`、`p-[var(--spacing-16)]` | 严禁书写 `h-[44px]`；裸 `p-4` 仅在明确需要 4px 时使用 |
| **焦点指示器** | 信任全局基线 `:focus-visible`（3px accent 环 + 3px 偏移） | 严禁写 `outline-none`，严禁在组件中写 `focus-visible:ring-*` |
| **无障碍标签** | 纯装饰图标添加 `aria-hidden="true"`，图标按钮必须添加 `aria-label` | 严禁裸露无无障碍说明的 SVG 动作按钮 |
| **变体管理** | 使用 `cva()` 定义标准变体与尺寸 | 严禁手写嵌套三元运算符或多重字符串拼接 |
| **导入约定** | 遵循 FSD 分层与相对路径（如 `../../lib/cn`） | 严禁混用 `@/` 别名导致 TS 检查与 FSD 隔离失效 |

---

## 8. 响应式与多语种容错（Responsive & Internationalization）

### 8.1 断点与页面宽度
* 原型的 `max-width` 边界为 600 / 820 / 1020px。
* Tailwind min 变体使用 `sm=601px` / `md=821px` / `lg=1021px`，避免边界值同时命中两套规则。
* 600px 及以下使用 14px gutter；601–820px 使用 18px gutter；821px 以上进入平板/桌面布局。
* `xl=1180px` 为完整桌面视图；内容区最大宽度 `1200px`（`--container-shell`）。
* 桌面页面 gutter 为 24px；**禁止用固定 48px 写死移动端外边距**。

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
