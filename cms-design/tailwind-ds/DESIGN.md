# DESIGN.md — 知间 Atlas UI 设计系统权威规则（UI 任务按需加载）

> **加载条件**：本文件由 `AGENTS.md` 按需引用。仅当任务涉及 UI / 组件 / 样式 / 设计令牌 / 主题 / 无障碍时读取；纯构建配置、依赖、文档等非 UI 任务无需加载。
> 适用对象：Claude Code / Cursor / Copilot 等 AI coding agent，以及接手本仓库的开发者。
> 本文件是**设计规则的唯一权威**。与口述需求冲突时以本文件为准；要改规则先改本文件，再改代码。
> 上游规范：`../docs/design-system/DESIGN-SYSTEM.md`（语义与决策）、`../docs/design-system/tokens.json`（机器可读令牌）。

---

## 1. 仓库职责边界

| 路径 | 谁负责 | 允许做什么 |
|---|---|---|
| `src/styles/tokens.css` | 设计系统专家 | `@theme` 令牌定义、深浅两套值、兼容别名。**组件作者只读，禁止修改** |
| `src/styles/theme.css` | 设计系统专家 | 主题激活选择器、`color-scheme`、令牌降级。**组件作者只读** |
| `src/styles/index.css` | 设计系统专家 | 入口与全局基线。**组件作者只读** |
| `src/components/primitives/` | 本文件读者 | 组件实现、cva 变体、组件级 README |
| `src/components/index.ts` | 本文件读者 | barrel export，新组件必须在此导出 |
| `src/lib/cn.ts` | 本文件读者 | 唯一的 className 合并入口 |
| `src/App.tsx` | 本文件读者 | 组件画廊（可用性证明），不是产品页面 |
| `package.json` / `vite.config.ts` / `tsconfig.json` | 脚手架 | 除非明确要求，不动 |

**跨层铁律**：组件代码只消费 `@theme` 令牌生成的 utility 类；需要新令牌时向设计系统专家提需求，**不得在组件里绕过令牌直接写值**。

---

## 2. Token 使用铁律

1. **禁止硬编码颜色**：不写 `#b94740`、`rgb(...)`、`hsl(...)`；禁止 arbitrary value `bg-[#b94740]`、`text-[rgb(41_43_42)]`。
2. **禁止硬编码尺寸覆盖令牌**：不写 `h-[36px]`、`p-[14px]`、`rounded-[10px]`。
   允许且必须使用 **token 引用型 arbitrary value**：`h-[var(--button-height-md)]`、`px-[var(--input-padding-x)]`、
   `min-w-[calc(var(--spacing)*88)]`。字面值 arbitrary 一律打回，token 型 arbitrary 是尺寸的正确写法。
3. **名字看起来重复是对的**：`--color-bg-surface` → `bg-surface`，`--color-ink-secondary` → `text-ink-secondary`。第一个 `bg-`/`text-` 是 utility 前缀，后面是 token 名，**不要为了好看自造短别名**。
4. **状态色只用于状态**：`success / warning / danger / info` 表达状态；分类用 aux 色。禁止用 `danger` 表达"强调"、用 `success` 表达"通过筛选"。
5. **深浅主题由令牌层负责**：组件里**禁止**出现 `dark:` 前缀改色。写了 `dark:bg-...` 就是绕过令牌，评审直接打回。
6. **断点用已定义的 4 档**：`sm=640 / md=820 / lg=1020 / xl=1180`，来自 `--breakpoint-*`。禁止自带 `min-[900px]:` 之类任意断点。

常用映射（完整表见 `src/styles/tokens.css`）：

| 用途 | 令牌类 |
|---|---|
| 页面底 / 卡片面 / 抬升 / 凹陷 | `bg-page` / `bg-surface` / `bg-raised` / `bg-sunken`（**优先短名**；全称 `bg-bg-surface` 等价但啰嗦） |
| 输入框底 / 描边 / 焦点描边 | `bg-input` / `border-border-input` / `border-border-focus` |
| 文字三级 | `text-ink` / `text-ink-secondary` / `text-ink-tertiary` |
| 主色与反白 | `bg-accent` / `hover:bg-accent-hover` / `text-on-accent` |
| 焦点 | **不要写在组件里**：`src/styles/index.css` 的全局 `:focus-visible` 已是 3px 实色 outline + 2px 偏移 |
| 输入框焦点 | `focus:border-border-focus`（描边双信号的一半）；环仍由全局基线提供 |
| 圆角 | `rounded-xs` 6 / `rounded-sm` 8 / `rounded-md` 10 / `rounded-lg` 12 / `rounded-xl` 16 / `rounded-pill` / `rounded-circle` |
| 阴影 | `shadow-e1` / `shadow-e2` / `shadow-e3` / `shadow-e4` / `shadow-accent` |
| 字阶 | `text-2xs` 11 / `text-xs` 12 / `text-sm` 13 / `text-md` 14 / `text-lg` 16 / `text-xl` 20 / `text-2xl` 26 / `text-3xl` 34 |
| 字重 | `font-regular` 400 / `font-medium` 550 / `font-semibold` 700 / `font-display` 800 |
| 间距 | **注意**：`--spacing-8/10/12/14/16/20/24/…` 已被覆盖成「数字即像素」，所以 `p-4`=**4px**、`pl-10`=**10px**，不是 16/40px！组件尺寸一律用 `var(--spacing-N)` 显式写：`p-[var(--spacing-16)]`、`pl-[var(--spacing-40)]` |

### 2.1 尺寸类名迁移陷阱（必读）
本项目把 spacing 基座改为 `--spacing: 1px`，并把 `--spacing-8` 等具名档也定义成「数字即像素」——**任何数字 N 都严格等于 N px**：

| 你可能以为 | 实际解析 | 正确写法 |
|---|---|---|
| `h-8` = 32px | **8px** | `h-[var(--button-height-sm)]` |
| `h-10` = 40px | **10px** | `h-[var(--button-height-lg)]` |
| `p-4` = 16px | **4px** | `p-[var(--spacing-16)]` |
| `pl-10` = 40px | **10px** | `pl-[var(--spacing-40)]` |

连 `1.5` / `2.5` / `3` / `3.5` 也是 1.5 / 2.5 / 3 / 3.5 px，**不存在 4px 倍数回退**。
所以「列出例外档」也不安全——唯一可靠规则是：

**组件里不写任何数字 spacing 类，一律 `var(--spacing-N)` / `var(--button-height-*)` 显式化。**
需要 88px 这类没有具名档的值时，用 `calc(var(--spacing)*88)`，不要写 `min-w-88`
（虽然当前基座下它也对，但那是在依赖实现细节，不是依赖令牌契约）。

---

## 3. 组件写法

### 3.1 cva 是唯一的变体容器
- 用 `cva(base, { variants, compoundVariants, defaultVariants })` 定义全部视觉变体。
- **禁止**手写 `variant === 'danger' ? '...' : '...'` 之类的三元拼接，也禁止在 JSX 里堆几十个条件类。
- 变体名用规范里的名字：`primary / secondary / ghost / danger / link`；尺寸 `sm / md / lg / icon`。
- 导出 `xxxVariants` 与 `type XxxVariant = NonNullable<VariantProps<typeof xxxVariants>['variant']>`，供外部扩展。

### 3.2 什么时候用 `cn()`
只要组件同时有「cva 结果」与「调用方传入的 `className`」，就必须 `cn(cva(...), className)`。
`cn = twMerge(clsx(...))`，后写的同类工具类会覆盖先写的——这是调用方定制组件的安全通道。
**不要**自己实现 `classNames()`，**不要**在 `cn()` 里塞魔法字符串。

### 3.3 Props
- `interface XxxProps extends HTMLAttributes<HTMLElement>, VariantProps<typeof xxxVariants> {}`。
- 原生冲突用 `Omit`（例：Input 的 `size` 是组件档位，故 `Omit<InputHTMLAttributes<HTMLInputElement>, 'size'>`）。
- `forwardRef` 转发到真实 DOM 节点；函数组件同理。
- 布尔状态 prop 命名用形容词（`invalid`、`loading`），不用 `isInvalid`。

### 3.4 无障碍（不可协商）
- 可点元素的焦点环由**全局基线**统一提供；组件里**禁止** `focus-visible:ring-*` 与 `outline-none`，否则会出现两圈指示器。
- 禁用：原生 `<button disabled>` / `<input disabled>`；需要保留可聚焦时用 `aria-disabled` 并自行阻止行为。
- loading：`aria-busy` + `aria-disabled`，**不要**用原生 `disabled`（会掉出 Tab 序列，用户读不到原因）。
- 纯图标：`aria-hidden="true"`；图标按钮必须给 `aria-label`。
- 错误：`aria-invalid` + 外部 `role="alert"` 的文案，组件不自己生成错误信息。
- 装饰性伪元素（圆点、色条）不得成为唯一语义信号。

---

## 4. 深色模式

主题机制：`localStorage['zhijian-theme']` → `html[data-theme-resolved="light|dark|system"]`。
`system` 态清除属性与存储，把控制权交还 CSS 的 `html:not([data-theme-resolved])` 兜底。
令牌层为每个语义色提供浅/深两套值（如 `--color-accent` 浅 `#b94740` / 深 `#f09380`）。

**组件层三条硬规则**：
1. 不写 `dark:` 变体改色；颜色一律语义令牌类。
2. 不写 `html[data-theme-resolved='dark'] .my-component { ... }` 这类选择器。
3. 需要"主题无关"的固定色时（如品牌 mark 横条），用专门的语义令牌 `--color-bg-mark-bar`，不用灰色兜底。

例外只可能是令牌层自己的激活块，且在 `src/styles/`，不归组件作者。

---

## 5. 新增组件标准流程

1. **先查规范**：`../docs/design-system/DESIGN-SYSTEM.md` 的 B1–B18 是否已有该组件；已有则按规范实现，不另起炉灶。
2. **建文件**：`src/components/primitives/Xxx.tsx`，cva 定义变体 + `forwardRef` + Props 接口。
3. **导出**：在 `src/components/index.ts` 加 export（组件、variants、类型都要）。
4. **补文档**：在 `src/components/primitives/README.md` 加 props 表与变体语义；若新增了状态映射，写进本文件。
5. **补画廊**：在 `src/App.tsx` 加一个 `Section`，展示全部变体与状态，并至少一条三语文案。
6. **自检**：`npx tsc --noEmit`（strict + noUnusedLocals/noUnusedParameters）；确认无 hex、无 arbitrary value、无 `dark:`、focus-visible 可见。

**不要**因为"只是临时演示"就跳过第 3/4/5 步——画廊是外部判断系统是否可用的唯一证据。

---

## 6. 扩展已有组件

- 加新 variant：在 cva 的 `variants` 里加键，同步更新 `ButtonVariant` 类型导出、README、画廊。**颜色必须来自已有语义令牌；缺色先找设计系统专家。**
- 加新 size：只能用既有档位（32/36/40），不得为"再小一点"新增 34px。
- 加新 prop：优先透传原生 HTML 属性；确实需要新语义时再扩展 Props，并在 README 写清何时用。
- **禁止**通过 `className` 传入覆盖色值来"临时改色"——`cn()` 允许覆盖尺寸/间距，但覆盖 token 色等于绕开设计系统。

---

## 7. 状态 → 语义色调映射（唯一表）

| 状态 | tone | 令牌类 |
|---|---|---|
| published / approved / active | success | `bg-success-surface text-success-ink` |
| pending | warning | `bg-warning-surface text-warning-ink` |
| reviewing | info | `bg-info-surface text-info-ink` |
| rejected / spam | danger | `bg-danger-surface text-danger-ink` |
| draft / inactive | neutral | `bg-sunken text-ink-secondary` |

映射表实现在 `StatusPill.tsx` 的 `statusTone`，**禁止在业务代码里复制一份**。

---

## 8. 禁止项清单（提交前逐条自查）

- [ ] 没有 `#hex`、`rgb(`、`hsl(`、`bg-[#...]`、`h-[Npx]`、`rounded-[Npx]`；尺寸走 token 引用型写法（用 var() 引用具名令牌），见 §2.1
- [ ] 没有 `dark:` 变体、没有组件内的主题属性选择器
- [ ] 没有 `variant === ...` 式巨型三元拼接；变体都在 cva 里
- [ ] 没有绕过 `cn()` 的 className 拼接
- [ ] 没有组件级 focus ring / `outline-none`（焦点由全局基线统一承担）
- [ ] 图标都有 `aria-hidden`，图标按钮都有 `aria-label`
- [ ] 禁用/loading/错误态都用了原生属性或 aria 属性
- [ ] 新组件已 barrel export、README 有 API 表、App 画廊有展示
- [ ] `npx tsc --noEmit` 通过（strict、noUnusedLocals、noUnusedParameters）

---

## 9. 三语容错基线

日文/英文相对中文膨胀 1.3–1.6×。所有含文字的容器：
- 用 `min-w-*`，不用固定 `width`；
- flex 容器默认 `flex-wrap`，子项 `min-w-0`；
- 关键操作（按钮文字、当前项标题）不截断，**禁止** `truncate` / `text-ellipsis`；
- 状态名是枚举值，`StatusPill` 用 `nowrap`；超长时缩写 + `title` 补全，不换行。
