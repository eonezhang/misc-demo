# Tailwind v4 令牌层 · 使用契约

本目录是「知间 CMS」设计系统在 **Vite + React 19 + TypeScript + Tailwind CSS v4** 项目中的令牌落点。视觉数值以 `cms-design/index.html`、`cms-design/styles.css` 和应用根目录 `DESIGN.md` 为真源；语义状态色仍与上游设计系统同步。**任何色值、间距、字号都不许在组件里写第二遍**。

## 文件与顺序

| 文件 | 职责 |
|---|---|
| `index.css` | 入口，`@import "tailwindcss"` → `apps/theme-tokens.css` → `apps/theme.css`，加全局 `@layer base` 重置 |
| `tokens.css` | `@theme` 块：primitive 色阶 + semantic 浅色值 + 全部 scale + 组件规格 |
| `theme.css` | `@custom-variant dark` + 深色语义色/阴影覆盖 + 系统偏好兜底 |
| `README.md` | 本文件：映射规则与 AI agent 判定规则 |

`main.tsx` 已引入 `./styles/index.css`，**不要重复 import 子文件**。

---

## 一、命名映射规则（可预测的机械规律）

| 旧令牌（`--ds-*`） | Tailwind v4 | 生成的工具类 | 例 |
|---|---|---|---|
| `--ds-color-{path}` | `--color-{path}` | `bg-*` / `text-*` / `border-*` | `--ds-color-accent` → `--color-accent` → `bg-accent` |
| `--ds-sand-100` / `--ds-coral-600` 等 primitive | `--color-sand-100` / `--color-coral-600` | 同上（但**业务层禁用 primitive**） | `--ds-coral-600` → `text-coral-600` ❌ 不要这样用 |
| `--ds-space-N` | `--spacing-N` | `p-N` / `gap-N` / `w-N` / `m-N` | `--ds-space-12` → `p-12` |
| `--ds-radius-{name}` | `--radius-{name}` | `rounded-{name}` | `--ds-radius-xl` → `rounded-xl` |
| `--ds-shadow-{name}` | `--shadow-{name}` | `shadow-{name}` | `--ds-shadow-e3` → `shadow-e3` |
| `--ds-text-{name}` | `--text-{name}` | `text-{name}` | `--ds-text-md` → `text-md` |
| `--ds-leading-{name}` | `--leading-{name}` | `leading-{name}` | `leading-relaxed` |
| `--ds-weight-{name}` | `--font-weight-{name}` | `font-{name}` | `font-medium`（= 550，非默认 500） |
| `--ds-tracking-{name}` | `--tracking-{name}` | `tracking-{name}` | `tracking-snug` |
| `--ds-ease-{name}` | `--ease-{name}` | `ease-{name}` | `ease-base` |
| `--ds-duration-{name}` | `--duration-{name}` | `duration-{name}` | `duration-fast` |
| `--ds-bp-{name}` | `--breakpoint-{name}` | `{name}:` 变体 | `md:grid-cols-2`（md = **820px**） |
| `--ds-z-{name}` | `--z-{name}` | 无原生类，用 `z-[var(--z-name)]` | `z-[var(--z-modal)]` |
| `--ds-nav-item-height` 等组件规格 | `--button-height-md` 等 | 无原生类，用 `h-[var(--button-height-md)]` | 见 tokens.css 末段 |
| `--ds-btn-disabled-opacity` | `--button-disabled-opacity` | 无原生类，用 `disabled:opacity-[var(--button-disabled-opacity)]` | `.48`，禁用态只用 opacity 不换色（B1）|

**camelCase → kebab-case**：JSON 里的 `onAccent` / `successSurface` / `inkTertiary` 映射为 `--color-on-accent` / `--color-success-surface` / `--color-ink-tertiary`。

### ⚠️ 最大的坑：间距类名被重定义了

Tailwind 默认 `p-2` = 8px。本系统 **`p-2` = 2px**（`--spacing-2: 2px`），`p-4` = 4px、`p-10` = 10px、`p-14` = 14px……**间距类的数字就是像素数**。

这是刻意与 `--ds-space-N` 同名同值，好处是旧代码迁移时数字不变；代价是**凭 Tailwind 肌肉记忆写出来的间距会缩成 1/4**。具名档位为 `0/2/4/6/8/10/12/14/16/18/20/24/28/32/36/40/48/56/60/64/80/96`；其他原型值使用 `calc(var(--spacing)*N)`。

**基座 `--spacing` 必须是 `1px`**（本层已设），不能是 Tailwind 默认的 `0.25rem`。原因：Tailwind v4 对**没有字面量 `--spacing-N` 键**的数字按 `calc(var(--spacing) * N)` 兜底。若基座是 `0.25rem`（4px），则清单外的数字会突然变成 4 倍——`h-9` = 36px、`h-36` = 144px，而清单内的 `h-8` = 8px（`--spacing-8` 字面量胜出）。同一个类名前缀两套规则，AI agent 无法自查。基座设为 `1px` 后，**任何**数字 N 都稳定等于 N px，字面量键只是把设计档位显式登记，不再制造例外。

> ⚠️ **对组件作者尤其重要**：按钮为 38/44/48px，输入为 36/46/48px，这是**组件规格**，不是间距档位。组件高度一律用 `h-[var(--button-height-md)]` / `h-[var(--input-height-md)]` 取值。

---

## 二、深色主题怎么工作

1. **不改 primitive 色阶**。深色只覆盖 *semantic* 变量，所以 `bg-page` / `text-ink` / `border-subtle` 自动换色，而 `--color-coral-600` 永远是 `#b94740`。
2. `theme.css` 用产品既有属性定义 variant：

   ```css
   @custom-variant dark (&:where([data-theme-resolved="dark"], [data-theme-resolved="dark"] *));
   ```

   因此 `dark:bg-surface` 这类写法与 `html[data-theme-resolved="dark"]` 对齐，**不依赖 `prefers-color-scheme` 作唯一来源**。
3. 深色取值集中在 `:root` 的 `--ds-dark-*` 冷存储；两个激活选择器（显式属性 / 无属性且系统暗）只做同名 `--color-*` 赋值。**改深色值只改冷存储一处。**
4. `tokens.css` 刻意用普通 `@theme`，**不是 `@theme inline`**：`inline` 会把值编译进工具类，运行时覆盖 `--color-*` 就失效，深色会静默变成浅色值。

**组件作者不需要写 `dark:` 来换背景/文字/边框**——它们走语义变量，自动切换。只有"深色下要改变布局或结构"时才用 `dark:` 变体。

---

## 三、AI agent 该用哪个令牌（判定规则）

按下面顺序判断，命中即停：

1. **色值是"这个界面区域是什么"？** → 用 surface 语义：`bg-page` / `bg-surface` / `bg-raised` / `bg-sunken` / `bg-input`。
   便捷别名 `--color-page|surface|raised|sunken|input` 与全称指向同一变量，优先用短名。
2. **色值是"文字/图标是什么角色"？** → `text-ink` / `text-ink-secondary` / `text-ink-tertiary` / `text-ink-disabled` / `text-ink-inverse`。
   ⚠️ `ink-tertiary` **只能落在 page / surface / raised 底上**；在 sunken / selected / disabled 底上浅色只有 4.38 / 4.32 / 4.15:1，不达 AA，须改 `ink-secondary`（见 DESIGN-SYSTEM.md A2.2 的 48 格矩阵）。
3. **色值表达状态** → `success-*` / `warning-*` / `danger-*` / `info-*` 四族，含 `surface / ink / border / solid / on-solid`。
   **不要**用四辅色 `aux-mint|apricot|blue|pink` 表达状态——那是内容分类色。
4. **色值表达内容分类** → `aux-mint` / `aux-apricot` / `aux-blue` / `aux-pink` 及对应 `*-ink`。
5. **强调/交互** → `accent`（主操作与链接）、`accent-hover`、`on-accent`、`focus-ring`（实色焦点环）。
   **后台侧栏当前项**例外：`bg-aux-pink` + `text-aux-pink-ink` + 左 3px accent 竖条，**三者缺一即违规**（DESIGN-SYSTEM.md C3）。
   `focus-halo` 是**装饰性柔光，不是焦点指示器**，不得用它替代 `focus-ring`。
6. **Primitive 色阶（`sand-*` / `coral-600` 等）**：仅供令牌层内部溯源。业务组件引用 primitive = 评审打回。
7. **尺寸/间距/圆角/阴影** → 一律用工具类档位；没有对应档位时先质疑需求，**不要写任意 px**。
8. **组件规格**（按钮 38/44/48、图标 40、输入 36/46/48、卡片内距 `space-16` 等）→ 用 `h-[var(--button-height-md)]`、`p-[var(--card-padding)]` 这类 `var()` 取值，不要在组件里复制像素数。

---

## 四、与旧系统的差异（迁移时需知道）

| 项 | 旧（静态原型） | 本 Tailwind 层 |
|---|---|---|
| 字号 md | 14px | 14px（一致），但 Tailwind 默认 `text-md` 不存在，本层新增 |
| 字号 sm | 13px | 13px（覆盖 Tailwind 默认 14px） |
| 断点 sm / md | 600px / 820px | **600px / 820px**；600px 对齐原型移动切换点 |
| 间距 `p-2` | 2px | 2px（覆盖 Tailwind 默认 8px） |
| 字重 `font-medium` | 550 | 550（覆盖默认 500）；`font-semibold` = 700（覆盖默认 600） |
| 焦点环 | 3px 实色 accent + 3px offset | 同，写在 `index.css` 的 `:focus-visible` |
| 主题存储键 | `zhijian-theme` | 沿用（由应用脚本负责，本层只读属性） |

---

## 五、同步规则

- 视觉改动先对照 `cms-design/index.html`、`cms-design/styles.css` 与应用根目录 `DESIGN.md`；确定值后同步 `tokens.css`。
- 状态/主题语义仍需与上游 `docs/design-system/tokens.json` 保持一致；视觉几何与原型冲突时先更新 `DESIGN.md`。
- 同步后自查三件事：
  1. `--color-*` 与 DESIGN.md 的语义色一致；
  2. `theme.css` 冷存储与 semantic.dark 取值一致；
  3. 两个主题激活选择器覆盖的令牌集合**完全相同**（可用脚本做键集合差集）。
- 不要创建 `tailwind.config.js`——v4 用 `@theme`，配置式写法不会生效。
