# 知间 CMS 设计系统规范 DESIGN-SYSTEM.md

| 项 | 内容 |
|---|---|
| 版本 | 1.0.0（冻结候选） |
| 上位契约 | `00-需求摘要.md`（Phase 1 冻结） |
| 数值真源 | `design-tokens.css`（唯一）· 机器可读副本 `tokens.json` |
| 迁移手册 | `AUDIT.md` |
| 适用范围 | 前台 18 页 + 后台 11 视图，共 29 个页面视图，零构建 |
| 核心命题 | **品牌一个像素都不改，但每个数值都必须有名字。** |

---

## 0 · 品牌定位与学派坐标

### 0.1 四个调性关键词（从现有令牌反推，不是凭空设定）

| 关键词 | 令牌证据 | 在规范中的落点 |
|---|---|---|
| **温润纸感** | `page #fcfbf8` / `surface #fffefa` 偏暖米白，`mark-bar #fff8f2` | A1 表面阶梯保留「纸 → 面 → 浮层」的极窄亮度差（0.965 / 0.990 / 1.000） |
| **克制的一点红** | 全站唯一主色 `#b94740`（陶土红，低饱和），辅色全部低饱和 soft/ink 配对 | A1 主色只有 1 个色相族；danger 与 accent 色相仅差 2°，用**语义+图标+位置**区分而非色相 |
| **柔和墨色** | `ink #292b2a` 带绿灰倾向，`line #e8e6df` 带暖 | A1 中性色分两支：暖纸 `sand-*` 与墨绿 `slate-*`，深色主题不是浅色阶的简单反转 |
| **精密而安静** | 圆角 16px 统一、`-0.02em` 负字距、`1.6` 行高、`cubic-bezier(.16,1,.3,1)` | A3/A5/A7 把「安静」编码为：字距只在大字号收紧、圆角随尺寸加速增长、动效只有 3 档且主缓动唯一 |

### 0.2 学派坐标

- **主：Modern Minimal** —— 承担结构纪律：有限阶梯、12 列栅格、状态完整性。
- **辅：Soft Warm** —— 承接暖底、16px 圆角、柔和辅色，这是品牌的真实性格。
- **后台局部：Tech Utility 轻量版** —— 仅体现在密度（正文 14→13）、表格、图表。**不引入等宽字体**（会与「温润纸感」冲突），**不做深色主调**。
- **明确排除**：Editorial Monocle（现有字族全是无衬线，无衬线-衬线混排基础，强推会推翻品牌）、Brutalist（与暖底、圆角、低饱和辅色完全相反）。

### 0.3 本规范的三条阅读约定

1. 所有令牌名写作 `--ds-xxx`，组件级写作 `--ds-btn-xxx`。旧变量名（`--accent` 等）只出现在兼容层与 `AUDIT.md`。
2. 每个决策后面给出「**为什么不取相邻值**」。这是 K8 的验收方式。
3. 组件规范中的 CSS 片段是**可直接粘贴的**配方，不是示意。

---

# A · 品牌基础

## A1 色彩体系

### A1.1 三层命名结构

```
Primitive（原始值）      --ds-coral-600        #b94740         ── 是什么颜色
      ↓
Semantic（语义）         --ds-color-accent     主操作/激活      ── 用在哪里
      ↓
Component（组件）        --ds-btn-primary-bg   = accent        ── 哪个零件用
```

**规则**：业务 CSS 只允许引用 Semantic 与 Component 两层。Primitive 是「溯源层」，出现 `var(--ds-coral-600)` 在组件里即视为违规（同 M10 的评审项）。

### A1.2 Primitive 色阶

**中性 · 暖纸 `sand-*`（浅色主题使用）**

| 令牌 | 值 | Y 相对亮度 | 用途 |
|---|---|---|---|
| `--ds-sand-0` | `#ffffff` | 1.000 | 输入框底 / 浮层底 |
| `--ds-sand-50` | `#fffefa` | 0.990 | 卡片面 |
| `--ds-sand-100` | `#fcfbf8` | 0.965 | 页面底（品牌纸感） |
| `--ds-sand-150` | `#f7f6f1` | 0.920 | 凹陷面：表头、代码、内嵌区 |
| `--ds-sand-200` | `#f1f0ec` | 0.871 | 禁用底 |
| `--ds-sand-300` | `#e8e6df` | 0.791 | 分隔线 |
| `--ds-sand-400` | `#dcded9` | 0.725 | 输入框描边 |
| `--ds-sand-500` | `#c8cdc7` | 0.601 | 强描边 / hover 边界 |
| `--ds-sand-600` | `#a2aaa6` | 0.392 | 旧占位符（仅别名回溯用） |
| `--ds-sand-700` | `#7d8681` | 0.230 | 新占位符 / 禁用文字 |
| `--ds-sand-800` | `#6d7571` | 0.172 | 三级文字 |
| `--ds-sand-850` | `#59625e` | 0.117 | 二级文字 |
| `--ds-sand-900` | `#292b2a` | 0.024 | 一级文字 |
| `--ds-sand-950` | `#1b1f1d` | 0.013 | 最深 |

> **步值规则**：每 100 对应约 2 倍亮度差；亮度差不足时插入 50 档（`150/850`）。所以数值不是等距的——**等距是错的**，因为人眼对暗部的分辨力远高于亮部，等距阶梯在亮部会「看不出层级」、在暗部会「跳档」。

**中性 · 墨绿 `slate-*`（深色主题使用）**

| 令牌 | 值 | Y | 用途 |
|---|---|---|---|
| `--ds-slate-50` | `#f3f4ef` | 0.900 | 一级文字 |
| `--ds-slate-100` | `#c6cec7` | 0.603 | 二级文字 |
| `--ds-slate-200` | `#a7b0a9` | 0.421 | 三级文字 / 强占位符 |
| `--ds-slate-300` | `#8d968f` | 0.295 | 占位符 |
| `--ds-slate-400` | `#4c554e` | 0.086 | 强描边 |
| `--ds-slate-500` | `#3f4841` | 0.061 | 输入框描边 |
| `--ds-slate-600` | `#343b36` | 0.041 | 分隔线 |
| `--ds-slate-700` | `#262c28` | 0.024 | 抬升面（浮层） |
| `--ds-slate-800` | `#1e2320` | 0.016 | 卡片面 |
| `--ds-slate-900` | `#171c19` | 0.011 | 凹陷面 / 输入框底 |
| `--ds-slate-950` | `#151917` | 0.009 | 页面底 |

> **为什么深色不用 `sand` 反序**：深色的 `#151917` 带明显绿调，而浅色的 `#fcfbf8` 带明显暖调。直接反转会得到中性灰，丢掉「柔和墨色」的品牌性格。因此深色是**独立的一支色阶**，两者的关系是「同一家族的两个分支」，不是镜像。

其余色阶（`coral` / `red` / `green` / `amber` / `blue` / `pink`）完整值见 `design-tokens.css` 第 1 段与 `tokens.json.primitive`。品牌锚点全部原值冻结：

| 品牌锚点 | 值 | 色阶位置 |
|---|---|---|
| 主色 accent | `#b94740` | `coral-600` |
| accent-dark | `#9f3a34` | `coral-700` |
| 深色 accent | `#f09380` | `coral-300` |
| danger | `#b93d37` | `red-500` |
| 深色 danger | `#ff9c92` | `red-300` |
| mint / mint-ink | `#dff1e8` / `#245c46` | `green-100` / `green-600` |
| apricot / apricot-ink | `#f8e8c9` / `#775316` | `amber-100` / `amber-600` |
| blue-soft / blue-ink | `#e6f1fb` / `#2b5c87` | `blue-100` / `blue-600` |
| pink-soft / pink-ink | `#fbe9ef` / `#873f5c` | `pink-100` / `pink-600` |

### A1.3 Semantic 色彩全表（含新增 success / warning）

**表面（elevation 0–2）**

| 令牌 | 浅色 | 深色 | 说明 |
|---|---|---|---|
| `--ds-color-bg-page` | `#fcfbf8` | `#151917` | 页面底 |
| `--ds-color-bg-sunken` | `#f7f6f1` | `#171c19` | 凹陷：表头、内嵌区（新增层级） |
| `--ds-color-bg-input` | `#ffffff` | `#171c19` | **输入框底**（见 A2.3 第 4 条：两主题方向相反） |
| `--ds-color-bg-surface` | `#fffefa` | `#1e2320` | 卡片面 |
| `--ds-color-bg-raised` | `#ffffff` | `#262c28` | 浮层：Modal / Dropdown |
| `--ds-color-bg-header` | `rgba(252,251,248,.96)` | `rgba(21,25,23,.94)` | 顶栏（半透明 + blur 12px） |
| `--ds-color-bg-mark-bar` | `#fff8f2` | `#2a1512` | 品牌 mark 横条（**K1 禁改**） |
| `--ds-color-surface-hover` | `rgba(255,255,255,.6)` | `rgba(255,255,255,.045)` | hover 叠加层 |
| `--ds-color-surface-selected` | `#f7f4ee` | `#242a26` | 选中行 / 当前项 |
| `--ds-color-surface-disabled` | `#f1f0ec` | `#232825` | **新增**：禁用底（M1） |
| `--ds-color-thumb-border` | `rgba(41,43,42,.05)` | `rgba(255,255,255,.08)` | 缩略图 / 图片描边 |

> **为什么浅色浮层用纯白而不用更亮的米白**：`surface #fffefa` 与 `page #fcfbf8` 的亮度差只有 0.025，卡片靠描边+阴影区分。浮层如果再取米白，与卡片就完全无法区分；取纯白（1.000）才形成「page 0.965 < surface 0.990 < raised 1.000」的三级可辨阶梯。

**描边**

| 令牌 | 浅色 | 深色 |
|---|---|---|
| `--ds-color-border-subtle` | `#e8e6df` | `#343b36` |
| `--ds-color-border-strong` | `#c8cdc7` | `#4c554e` |
| `--ds-color-border-input` | `#dcded9` | `#3f4841` |
| `--ds-color-border-disabled` | `#e8e6df` | `#2c332e` |
| `--ds-color-border-focus` | `#b94740` | `#f09380` |

**文字层级**

| 令牌 | 浅色 | 深色 | 用于 | 浅色对比 | 深色对比 |
|---|---|---|---|---|---|
| `--ds-color-ink` | `#292b2a` | `#f3f4ef` | 标题、正文、表单值 | 13.77:1 | 16.05:1 |
| `--ds-color-ink-secondary` | `#59625e` | `#c6cec7` | 摘要、导航、说明 | 6.09:1 | 11.03:1 |
| `--ds-color-ink-tertiary` | `#6d7571` | `#a7b0a9` | 元信息、时间戳（**仅 page/surface/raised 底**） | 4.58:1（page）／4.38（sunken ⚠） | 7.97:1 |
| `--ds-color-ink-disabled` | `#7d8681` | `#7b847e` | 禁用文字 | 3.29–3.75:1（豁免） | 3.70–4.60:1 |
| `--ds-color-ink-placeholder` | `#7d8681` | `#8d968f` | 占位符 | 3.75:1（见 A2.5） | 5.66:1 |
| `--ds-color-ink-placeholder-strong` | `#6d7571` | `#a7b0a9` | 无可见 label 时的占位符 | 4.58:1 | 7.97:1 |
| `--ds-color-ink-inverse` | `#fcfbf8` | `#151917` | 深底上的文字 | — | — |

**主色与焦点**

| 令牌 | 浅色 | 深色 | 对比 |
|---|---|---|---|
| `--ds-color-accent` | `#b94740` | `#f09380` | 5.03:1 / 7.77:1 |
| `--ds-color-accent-hover` | `#9f3a34` | `#ffab99` | 6.49:1 / — |
| `--ds-color-accent-subtle` | `#fdf5f3` | `rgba(240,147,128,.12)` | 强调块底 |
| `--ds-color-on-accent` | `#ffffff` | `#2a1512` | 5.20:1 / 7.57:1 |
| `--ds-color-focus-ring` | `#b94740` | `#f09380` | 5.03:1 / 7.77:1 |
| `--ds-color-focus-halo` | `rgba(185,71,64,.32)` | `rgba(240,147,128,.4)` | 装饰性外光晕（= 旧 `--focus-ring` 原值；**不是焦点指示器**）|

> **`on-accent` 在深色里变深底（`#2a1512`）而不是继续用白字**：深色 accent 是`#f09380`（亮度 0.41），白字对比只有 2.29:1，不可用。深底浅字（7.57:1）是唯一合规解。这是 A2.3 提到的「允许非简单反转」的第一例。

**语义状态四族（M8 补齐）**

| 语义 | surface | ink | 对比 | solid | on-solid | 对比 |
|---|---|---|---|---|---|---|
| **success**（新） | `#dff1e8` / `#1d3a2e` | `#1a5740` / `#96dcb9` | 7.21 / 7.80 | `#2f7d5b` / `#6fcf9f` | `#fff` / `#16211c` | 4.99 / 8.75 |
| **warning**（新） | `#f8e8c9` / `#3b321d` | `#6b4306` / `#ecc87e` | 7.15 / 7.91 | `#a06c11` / `#e8b95c` | `#fff` / `#211a0c` | 4.52 / 9.46 |
| **danger** | `#fbe1de` / `#43211e` | `#9d2f2a` / `#ffb3aa` | 5.89 / 8.33 | `#b93d37` / `#ff9c92` | `#fff` / `#2a1512` | 5.55 / 8.58 |
| **info** | `#e6f1fb` / `#1d2f43` | `#2b5c87` / `#a8d0f5` | 6.15 / 8.45 | `#2b5c87` / `#a8d0f5` | `#fff` / `#12212f` | **7.04** / 9.61 |

> **为什么 success 的 surface 直接复用 `mint`，而不是另造一个新绿**：品牌里已经有且只有一个绿（`mint`）。再造一个绿会立刻出现「两个绿不一样」的漂移，正是本项目要治的病。
> **那 success 与 `mint` 的差别在哪里**：在 **ink** —— `success-ink #1a5740` 比 `mint-ink #245c46` 深 7%（Y 0.074 vs 0.085）。原因：state pill 是 12px + 650 的小字，需要更强的可读重量；而 `mint` 用在 Tag / topic 卡上是 12–18px 的装饰性色块，不需要那么重。**同一色相、两级重量**，这就是 success 与 aux-mint 的分工。
> warning 同理：`warning-ink #6b4306`（Y 0.072）比 `apricot-ink #775316`（Y 0.102）深一档。
> **为什么 `warning-solid #a06c11` 而不是更亮的琥珀**：白字需要 ≥4.5:1，`#b0791c` 只有 3.75:1；`#a06c11` 是同时满足「看得出是琥珀」与「白字达标」的最亮值。

**辅色族（内容分类，**不表达状态**）**

| 令牌 | 浅色 | 深色 | 唯一合法用途 |
|---|---|---|---|
| `--ds-color-aux-mint` / `-ink` | `#dff1e8` / `#245c46` | `#1d3a2e` / `#a9e2c5` | 内容分类 Tag、topic 卡、栏目主题色（绿） |
| `--ds-color-aux-apricot` / `-ink` | `#f8e8c9` / `#775316` | `#3b321d` / `#f0d492` | 内容分类（琥珀） |
| `--ds-color-aux-blue` / `-ink` | `#e6f1fb` / `#2b5c87` | `#1d2f43` / `#a8d0f5` | 内容分类（蓝） |
| `--ds-color-aux-pink` / `-ink` | `#fbe9ef` / `#873f5c` | `#3a2530` / `#f4b9ce` | 内容分类（珊瑚粉）+ 后台侧栏激活（见 C3） |

**浮层与工具**

| 令牌 | 浅色 | 深色 |
|---|---|---|
| `--ds-color-overlay` | `rgba(20,22,20,.5)` | `rgba(0,0,0,.62)` |
| `--ds-color-overlay-soft` | `rgba(20,22,20,.4)` | `rgba(0,0,0,.48)` |
| `--ds-color-tooltip-bg` / `-ink` | `#292b2a` / `#fcfbf8` | `#3a423d` / `#f3f4ef` |
| `--ds-color-skeleton-base` / `-shine` | `#efede7` / `#f8f7f3` | `#242a26` / `#2e3531` |

> **为什么遮罩用近黑中性色 `rgba(20,22,20,…)` 而不是纯黑**：纯黑在城市夜景/深色截图上会显得脏，带一点绿调的近黑与 `ink` 同源，视觉上更像「压暗」而不是「盖一块黑布」。

### A1.4 语义 → 辅色的映射关系（必须显式遵守）

```
success  ←  green-100 surface + green-700 ink     （不直接用 mint-ink）
warning  ←  amber-100 surface + amber-700 ink     （不直接用 apricot-ink）
info     ←  blue-100  surface + blue-600  ink     （= aux-blue 的全部值）
danger   ←  red-100   surface + red-600   ink     （不用 coral；不用 pink）
neutral  ←  sand-150/slate-900 surface + ink-secondary（**不是 ink-tertiary**：sunken 底上 tertiary 仅 4.38，见 A2.2）
```

**一句话规则**：**状态用语义色，分类用辅色。两者永不互换。**

---

## A2 色彩层级与对比度实测

### A2.1 表面阶梯与可叠加的阴影

| Level | 令牌 | 允许叠加的阴影 | 典型元素 |
|---|---|---|---|
| 0 平面 | `bg-page` / `bg-sunken` | `e0` 或 `e1` | 表格行、内嵌区、页面底 |
| 1 卡片 | `bg-surface` | `e1`～`e3` | 文章卡、统计卡、panel |
| 2 抬升 | `bg-raised` | `e3`～`e4` | 下拉菜单、Popover |
| 3 模态 | `bg-raised` + `overlay` 遮罩 | `e4`（唯一） | Modal、确认对话框 |

**约束**：`e4` 只允许用于**脱离文档流的顶层浮层**——Modal（`--ds-z-modal` 80）与 Dropdown / Popover（`--ds-z-dropdown` 50）。判断标准是「这个元素是否浮在页面之上、且可以被 Esc 关闭」。

**`e4` 明确不允许的场景**：卡片 hover、按钮 hover、表格行。这些用 `e1`～`e3`。理由是「呼吸感」：一屏 12 张卡片同时改变阴影，页面会整体闪动，与「精密而安静」直接冲突。卡片的可交互反馈用位移而非阴影（见 B14）。

### A2.2 对比度底线（已实测）

> ⚠ **本节曾出过一个结论级错误，已修正**：旧版写「✅ 全部达标（最低 `ink-tertiary` 4.58:1）」。4.58 是 `ink-tertiary` 对 **`page`** 底的值；换到 `bg-sunken` 底上只有 **4.38:1，不达 AA**——而**表格表头**正是 `bg-sunken` 底 + `ink-tertiary` 字，且每个后台视图都有。**同一个文字色在不同底色上对比不同，任何对比度结论都必须绑定具体底色。**

#### 文字色 × 底色 实测矩阵

**浅色主题**（行=文字令牌，列=该文字所在的背景令牌）

| 文字色 | `page` #fcfbf8 | `surface` #fffefa | `sunken` #f7f6f1 | `raised` #ffffff | `selected` #f7f4ee | `disabled` #f1f0ec |
|---|---|---|---|---|---|---|
| `ink` #292b2a | **13.77** | 14.12 | 13.17 | 14.25 | 12.98 | 12.50 |
| `ink-secondary` #59625e | **6.09** | 6.24 | **5.82** | 6.30 | 5.74 | 5.52 |
| `ink-tertiary` #6d7571 | 4.58 | 4.69 | **4.38** ⚠ | 4.74 | 4.32 ⚠ | 4.15 ⚠ |
| `ink-disabled` #7d8681 | 3.62 ⚠ | 3.72 ⚠ | 3.47 ⚠ | 3.75 ⚠ | 3.42 ⚠ | 3.29 ⚠ |

**深色主题**

| 文字色 | `page` #151917 | `surface` #1e2320 | `sunken` #171c19 | `raised` #262c28 | `selected` #242a26 | `disabled` #232825 |
|---|---|---|---|---|---|---|
| `ink` #f3f4ef | **16.05** | 14.43 | 15.62 | 12.89 | 13.25 | 13.55 |
| `ink-secondary` #c6cec7 | **11.03** | 9.92 | 10.73 | 8.86 | 9.10 | 9.31 |
| `ink-tertiary` #a7b0a9 | 7.97 | 7.16 | 7.75 | 6.40 | 6.57 | 6.72 |
| `ink-disabled` #7b847e | 4.60 | 4.14 ⚠ | 4.47 ⚠ | 3.70 ⚠ | 3.80 ⚠ | 3.88 ⚠ |

**怎么读这张表**

| 结论 | 说明 |
|---|---|
| `ink` / `ink-secondary` | **全 12 格通过 AA**（最低 5.52:1）。可安全用于任何底色 |
| `ink-tertiary` | **浅色下仅 `page` / `surface` / `raised` 三格达标**（4.58 / 4.69 / 4.74）。**禁止**用于 `sunken`（4.38）、`selected`（4.32）、`disabled`（4.15）三种底 —— 这三处一律改用 `ink-secondary` |
| `ink-tertiary` 深色 | 深色下全 6 格 ≥6.40，无此限制。**限制是浅色独有的**，所以不能用「深色没问题」推断浅色也没问题 |
| `ink-disabled` | 全部低于 4.5，属**豁免项**（禁用态），但需配合 `cursor: not-allowed` + `opacity` 双信号，且不得承载唯一信息 |

#### 分类达标结论（按底色绑定）

| 类别 | 标准 | 实测结论 |
|---|---|---|
| 正文（14px+）与 `ink` / `ink-secondary` 小字 | ≥ 4.5:1 | ✅ 全底色达标。浅色最低 **5.52:1**（`ink-secondary` on `disabled`），深色最低 **8.86:1** |
| `ink-tertiary` 小字 | ≥ 4.5:1 | ⚠️ **仅在 page / surface / raised 达标**（4.58–4.74）；`bg-sunken` 4.38 不可用 |
| 表格表头 | ≥ 4.5:1 | ✅ 已由 `--ds-table-header-ink` 改用 `ink-secondary`：**5.82:1**（原 `ink-tertiary` 4.38 ❌） |
| 状态胶囊中性档（draft / inactive） | ≥ 4.5:1 | ✅ 已改用 `ink-secondary`：draft 5.82、inactive 5.74（原 4.38 / 4.43 ❌） |
| 大字（≥20px 或 ≥16px 粗体） | ≥ 3:1 | ✅ 远超（最低 4.15:1） |
| 图标与图形（承担信息） | ≥ 3:1 | ✅ 达标 |
| 焦点环（新组件） | ≥ 3:1（SC 1.4.11） | ✅ 实色 `--ds-color-focus-ring`：5.03（浅）/ 7.77（深） |
| 焦点光晕（兼容旧用法） | 不承担识别职责 | ⚠️ `--ds-color-focus-halo` = 旧 `rgba(.,.32/.4)`，对白底约 1.9:1。**它不是焦点指示器**，只是视觉柔化；见 A2.6 与 AUDIT L-01a |
| 实心语义色上的文字 | ≥ 4.5:1 | ✅ success 4.99 / warning 4.52 / danger 5.55 / **info 7.04**（旧值 6.42 为笔误，已更正） |
| 禁用态 | 豁免，但需可辨 | ⚠️ 浅色 3.29–3.75、深色 3.70–4.60，配合 `not-allowed` 光标与 `opacity` 双信号 |

**硬规则（新增）**

1. **同一文字色在不同底色上对比不同。选令牌必须按「该文字实际落在哪个底色」验算**，不得引用令牌在 `page` 上的值代表全部场景。这条规则的缺失直接导致了上面的结论级错误。
2. **`ink-tertiary` 的使用限定**：仅允许落在 `page` / `surface` / `raised` 底（浅色）。落在 `bg-sunken`（表头/内嵌区）、`surface-selected`（选中行）、`surface-disabled`（禁用底）时**必须**改用 `ink-secondary`。
3. 新增任何「底色 + 文字色」组合，须在 A2.2 矩阵中补算该格数值，不得凭「另一个底色上达标」推断。

### A2.3 深色镜像的三条「非简单反转」规则

| # | 令牌 | 浅色 → 深色 | 为什么不能反转 |
|---|---|---|---|
| 1 | `accent` | 深红 `#b94740` → 浅珊瑚 `#f09380` | 深底上深红对比只有 2.4:1。深色主题里「主色」必须是**浅**的 |
| 2 | `on-accent` | 白 `#fff` → 深褐 `#2a1512` | 主色变浅后，上面的字必须变深才有对比 |
| 3 | 阴影 | `rgba(41,43,42,.07)` → `rgba(0,0,0,.34)` | 深色下阴影靠「更黑」而非「更透明」形成层次，透明度需提高到 4–5 倍 |
| 4 | 输入框底 `bg-input` | 纯白 `#ffffff` → 深墨 `#171c19` | **方向相反**：浅色下输入框比卡片更亮（凸起白片），深色下比卡片更暗（凹陷墨槽）。两个方向都是「凹/凸」隐喻的正确表达，强行统一会失去立体感 |
| 5 | 缩略图描边 `thumb-border` | 深色描边 `rgba(41,43,42,.05)` → 浅色描边 `rgba(255,255,255,.08)` | 浅色下用暗线勾边，深色下必须用亮线，否则深色背景上的图片边缘会消失 |

其余令牌（表面、描边、文字）遵循「越靠外层越暗」的一致方向，可视为反转。

### A2.4 禁止事项（硬约束）

1. 组件层出现 `#` 开头的 hex、或 `rgba(` 字面量 → **评审直接打回**。
   唯一例外：`rgba()` 作为**不透明度调色**（如 `box-shadow` 内部），且必须来自 `--ds-shadow-*` 令牌。
2. 禁止用 `opacity` 表达禁用态以外的任何语义（禁用态本身除外，见 B1）。
3. 禁止用辅色表达状态（A1.4）。
4. 禁止新增「近似色」：如果觉得 `ink-tertiary` 太浅，请提出修改令牌，不要在组件里写 `#7a837e`。

### A2.5 占位符的 AA 例外条款（**唯一一处刻意不达标**）

`--ds-color-ink-placeholder #7d8681` 对纯白底 3.75:1，低于 WCAG AA 的 4.5:1。这是**有据的折中**，不是疏忽：

- 若提到 4.5:1，占位符需要 `#6f7873`（4.56:1），它与 `--ds-color-ink-tertiary #6d7571` 几乎同色 → **空输入框看起来像已填内容**，可用性反而下降。
- 补偿措施（必须同时满足）：
  1. **每个字段必须有可见 `label`**（SC 3.3.2）。占位符永不承担唯一的字段标识职责。
  2. **无可见 label 的字段**（如顶栏搜索框、表格内联筛选），占位符改用 `--ds-color-ink-placeholder-strong`（`page` 底 4.58:1；输入框实际底色 `#ffffff` 上为 4.74:1 ✅，均达标）。
  3. 占位符只放示例值（"例如：标题、摘要…"），不放要求（"必填"要写进 label 或 help）。
- 该例外登记于 `AUDIT.md` 的「已知债务」，每次评审需确认补偿措施仍在。

### A2.6 已知可访问性债务（诚实登记，不在本期修复）

| 项 | 实测 | 说明 |
|---|---|---|
| 输入框描边 `#dcded9` | ≈1.35:1 对白底 | SC 1.4.11 要求交互组件边界 3:1。达标需 `#949b96`，会彻底改变「轻盈纸感」。**决策：接受债务**，补偿措施是「字段必有可见 label + 获焦时描边变 accent（5.03:1）+ 错误时描边变 danger」。 |
| 分隔线 `#e8e6df` | 1.21:1 | 分隔线属装饰，不承担组件识别职责，SC 1.4.11 不适用。 |
| 强描边 `#c8cdc7` | 1.56:1 | 同上；它只用于 hover 时的「边界变清晰」提示，非唯一提示。 |

---

## A3 字体与字号阶梯

### A3.1 字族与回退顺序

```css
--ds-font-sans:
  -apple-system, BlinkMacSystemFont,          /* macOS/iOS 系统字 */
  "PingFang SC",                              /* 简体中文字形（原有） */
  "Hiragino Sans", "Hiragino Sans GB",        /* 日文/中文补充（新增，修复日文回退） */
  "Yu Gothic UI", "Yu Gothic",                /* Windows 日文 */
  "Microsoft YaHei",                          /* Windows 中文（原有） */
  "Noto Sans SC", "Noto Sans JP",             /* Linux / Android */
  "Segoe UI", sans-serif;
```

> **为什么把 `Hiragino Sans` 插在 `PingFang SC` 之后而不是之前**：`PingFang SC` 不含假名，日文会继续往下找；插在它后面既能修好日文，又**不动中文字形优先级**——中文渲染零变化。这是 K1 的最小侵入做法。

### A3.2 字号阶梯：21 种 → 8 档

| 档位 | 令牌 | 值 | 定位 | 使用场景 |
|---|---|---|---|---|
| 1 | `--ds-text-2xs` | **11px** | micro | 角标数字、图表轴标签、侧栏分组标题、kbd |
| 2 | `--ds-text-xs` | **12px** | caption | 元信息、Tag、State Pill、eyebrow、表格辅助 |
| 3 | `--ds-text-sm` | **13px** | dense | **后台正文基准**、表格单元格、small 按钮 |
| 4 | `--ds-text-md` | **14px** | body | **前台正文/控件默认**、表单值、卡片摘要 |
| 5 | `--ds-text-lg` | **16px** | read | **长文阅读基准**（`body` 默认值）、大号输入、后台页标题 |
| 6 | `--ds-text-xl` | **20px** | title | 卡片标题 h3、KPI 数字 |
| 7 | `--ds-text-2xl` | **26px** | heading | 区块标题 h2 |
| 8 | `--ds-text-3xl` | **34px** | display | 页面标题 h1（流式下限） |

**为什么是「双段式」而不是等比数列**

- 11 → 12 → 13 → 14：步长 **+1px（线性）**。这一区间承载全部 UI 微调（表格 13、按钮 14、元信息 12），等比数列会给出 11.5 / 12.8 这种非整数，写进 CSS 后又是一次新的舍入漂移。
- 14 → 16（+2）→ 20（+4）→ 26（+6）→ 34（+8）：步长 **加速**。大字号需要的是「层级一眼可辨」，等差 +1 会让 20px 和 21px 并存（实测里 20/21/22 三个值确实是并存的）。

**旧值 → 新档完整映射**

| 旧值 | 出现次数 | 新档 | 说明 |
|---|---|---|---|
| 10px | 5 | 11px | 角标。10px 在 macOS 上已接近不可读下限；11px 是实测事实标准（×38） |
| 10.5px | 2 | 11px | 同上 |
| 11px | 38 | 11px | 原样 |
| 12px | 61 | 12px | 原样（第二大用户群） |
| 12.5px | 3 | 12px | 半像素在非 Retina 屏会渲染成 13px，制造不可控差异 |
| 13px | 78 | 13px | 原样（**最大用户群**，故必保留） |
| 14px | 49 | 14px | 原样 |
| 15px | 14 | 14px | 导航链接。14 与 16 之间没有第三档，导航取 14 更紧凑 |
| 16px | 11 | 16px | 原样（= `body` 默认） |
| 17px | 9 | 16px | 导语/摘要。17 是孤立值，并入阅读基准 |
| 18px | 7 | 20px | topic 标题、KPI 数字。18→20 差 2px，视觉上仍是「小标题」档 |
| 19px | 3 | 20px | 图标按钮容器内的字号 |
| 20px | 10 | 20px | 原样 |
| 21px | 2 | 20px | 品牌字（`.brand` 21px → 20px，视觉差 <1%，见 D3 禁改清单） |
| 22px | 4 | 20px | — |
| 24px | 4 | 26px | 卡片大标题 |
| 26px | 3 | 26px | 原样 |
| 27px | 1 | 26px | clamp 上限，已被 `--ds-text-fluid-3` 吸收 |
| 28px | 3 | 26px | 区块标题 |
| 30px | 3 | 34px | 页面标题，进入 display 档 |
| 32px | 1 | 34px | 同上 |

### A3.3 流式标题规则（解决「双轨制」）

**规则：`clamp()` 只允许出现在 4 个令牌里，且只用于首屏视觉焦点标题。**

| 令牌 | 值 | 允许使用的位置 |
|---|---|---|
| `--ds-text-fluid-hero` | `clamp(34px, 4.2vw, 56px)` | 首页 hero 的 `<h1>`（全站唯一） |
| `--ds-text-fluid-1` | `clamp(30px, 4vw, 44px)` | 页面级 `<h1>`：栏目页 / 文章页 / 搜索页 / 登录注册页 |
| `--ds-text-fluid-2` | `clamp(26px, 3vw, 34px)` | 区块级 `<h2>`：后台页头、编辑器标题 |
| `--ds-text-fluid-3` | `clamp(20px, 2.2vw, 26px)` | 卡片级 `<h3>`：轮播标题 |

**两条硬规则**

1. **每个 clamp 的下限必须等于一个固定档位**（34 = 3xl，26 = 2xl，20 = xl）。这样在窄屏上流式标题与固定档位自动对齐，不会出现「32px 的 bug」。
2. **clamp 之外，全站禁止第四种写法**。新页面遇到「想要更大一点」，答案永远是「用 3xl，或者提升到 fluid-1」，不是「写个 38px」。

> **为什么原来的 10 处 clamp 是问题**：不是 clamp 本身错，而是 10 个互不相关的手写值（下限 21/30/30/32/32/32/34/35/36/72，上限 27/42/44/44/46/50/52/56/128）没有名字。它们之间没有比例关系，等于把「拍脑袋」编码进了响应式。收成 4 个命名令牌后，clamp 从「随手写」变成「选一个」。

### A3.4 字重：7 种 → 4 档

| 令牌 | 值 | 旧值来源 | 用途 |
|---|---|---|---|
| `--ds-weight-regular` | **400** | 400 | 正文、表格内容、说明 |
| `--ds-weight-medium` | **550** | 550、600 | 中文小标题、弱强调（如当前导航项） |
| `--ds-weight-semibold` | **700** | 650、700、750 | **主力强调**：按钮、表头、Tag、KPI、选中导航 |
| `--ds-weight-display` | **800** | 800 | 仅角标数字与品牌字（全站 <10 处） |

> **为什么砍掉 650**：`Microsoft YaHei` 只有 Regular / Bold 两个字重，Windows 上 550–750 **全部折叠为 Bold**。也就是说 650 与 700 在主力用户群上渲染完全相同，保留 650 只是让 macOS 上多一个肉眼难辨的中间态，却让规范多一档。**观察不到差异的档位不该存在。**
> **`-0.04em` 字距只允许用于 `display` 档**（品牌字与大标题）；负字距在高字重小字号上会让汉字粘连。

### A3.5 行高与字距配对规则

| 场景 | 字号档 | `line-height` | `letter-spacing` | `font-weight` |
|---|---|---|---|---|
| 流式大标题 | fluid-hero / fluid-1 | `1.15` | `-0.04em` | 700 |
| 固定大标题 | 3xl / 2xl | `1.3` | `-0.02em` | 700 |
| 小标题 | xl / lg | `1.3` | `-0.02em` | 700 |
| 前台长文正文 | lg | `1.6` | `0` | 400 |
| 前台控件 / 摘要 | md | `1.5` | `0` | 400 |
| 后台正文 / 表格 | sm | `1.5` | `0` | 400 |
| 元信息 / Tag | xs | `1.4` | `0` 或 `0.08em` | 700 |
| 角标 | 2xs | `1` | `0.08em` | 800 |
| eyebrow（全大写） | xs | `1.4` | `0.12em` | 700 |

**配对约束**：`-0.02em` 只能配 `line-height ≤ 1.3` 的标题；正文若用负字距，行高必须提到 1.6 以上，两者不可同时收紧。

---

## A4 间距栅格

### A4.1 4px 基座 + 8–24 区间的 2px 微调档（Q5）

实测 616 条声明 / 40 个 px 值的峰值分布：**10px×70、8px×67、12px×53、14px×50、16px×50、18px×34**。这个节奏是「2px 粒度、8–24 区间密集」，**不是 4px 栅格**。

强行改成 4px 栅格意味着要改 200+ 条声明，且 10/14/18 三个值没有 4px 就近解（10→8 或 12，视觉差 20%）。所以规范**把事实形式化**：

| 区间 | 粒度 | 理由 |
|---|---|---|
| 0 – 24px | **2px** | 实测密集区。控件内距、图标间距、行距都在这。2px 是可感知的最小差异（Retina 下 4 物理像素） |
| 24px 以上 | **8px** | 垂直节奏。人眼对区块间距的容差远大于控件内距，8px 步长足够，且能形成「大块感」 |

### A4.2 间距令牌表

| 令牌 | 值 | 语义用途 |
|---|---|---|
| `--ds-space-0` | `0` | 归零 |
| `--ds-space-2` | `2px` | 描边内衬、图标光学修正 |
| `--ds-space-4` | `4px` | Tag 上下内距、角标偏移 |
| `--ds-space-6` | `6px` | chip 内距、kbd 内距、Tooltip 纵向内距 |
| `--ds-space-8` | `8px` | **图标↔文字间距（唯一值）**、按钮组、Tag 横向内距、表格单元格纵向 |
| `--ds-space-10` | `10px` | 控件内距基准（实测最高频） |
| `--ds-space-12` | `12px` | **按钮横向内距（sm/md）**、**输入框横向内距**、表单行距、标签内距 |
| `--ds-space-14` | `14px` | **按钮横向内距（lg）**、列表项内距、侧栏导航项、表格单元格横向 |
| `--ds-space-16` | `16px` | **卡片内距基准**、紧凑控件内距、移动端页边距 |
| `--ds-space-18` | `18px` | Toast 内距、宽幅元信息间距 |
| `--ds-space-20` | `20px` | **Modal 内容区内距**、宽松卡片内距 |
| `--ds-space-24` | `24px` | Toast 外边距、浮层头部内距、桌面页边距 |
| `--ds-space-28` | `28px` | 大卡片内距、区块内分隔 |
| `--ds-space-32` | `32px` | 区块间距（紧凑）、后台内容区左右内距 |
| `--ds-space-40` | `40px` | 区块间距（标准） |
| `--ds-space-48` | `48px` | 区块间距（宽松）、桌面页边距（=24×2） |
| `--ds-space-56` | `56px` | section 垂直内距（沿用现值） |
| `--ds-space-64` | `64px` | 两栏布局大间距 |
| `--ds-space-80` | `80px` | hero 垂直内距 |
| `--ds-space-96` | `96px` | 首屏留白上限 |

### A4.3 垂直节奏三档

| 档 | 令牌组合 | 用在哪 |
|---|---|---|
| **组件内距** | `space-8` / `space-10` / `space-12` / `space-14` | 按钮与输入框横向内距 `space-12`（按钮 lg 用 `space-14`）、表格单元格纵向 `space-8` |
| **卡片内距** | `space-16` / `space-20` / `space-28` | 文章卡、统计卡、panel（`space-16`）、Modal 内容区（`space-20`） |
| **区块间距** | `space-48` / `space-56` / `space-64` / `space-80` / `space-96` | section 上下、hero、页脚 |

**约束**：同一屏内**最多出现两种区块间距**。三种以上就没有节奏，只有噪声。

### A4.4 栅格与容器（M11）

| 令牌 | 值 | 说明 |
|---|---|---|
| `--ds-shell` | `1200px` | 内容最大宽度（沿用） |
| `--ds-gutter` | `24px` | ≥640px 时的左右内距（`calc(100% - 48px)` 的来源） |
| `--ds-gutter-sm` | `16px` | <640px 时的左右内距（`calc(100% - 32px)`） |
| `--ds-grid-columns` | `12` | 列数 |
| `--ds-grid-gap` | `24px` | 列间距 |
| `--ds-content-rail` | `296px` | 前台正文 + 右侧栏 |

```css
/* 容器标准写法（替换 .shell） */
.ds-shell {
  width: min(100% - var(--ds-gutter) * 2, var(--ds-shell));
  margin-inline: auto;
}
@media (max-width: 640px) {
  .ds-shell { width: calc(100% - var(--ds-gutter-sm) * 2); }
}

/* 12 列栅格（按需取，不用整站铺） */
.ds-grid-12 {
  display: grid;
  grid-template-columns: repeat(12, minmax(0, 1fr));
  gap: var(--ds-grid-gap);
}
/* 常用列宽 */
.ds-col-4  { grid-column: span 4; }
.ds-col-6  { grid-column: span 6; }
.ds-col-8  { grid-column: span 8; }
.ds-col-12 { grid-column: span 12; }
```

> **为什么列宽用 `minmax(0, 1fr)` 而不是 `1fr`**：这是**三语兼容（K3）的关键**。`1fr` 的默认最小值是 `auto`，长日文单词（如「コンテンツマネジメント」）会把列撑破，导致整行布局崩掉。`minmax(0,1fr)` 允许列收缩，配合子项的 `min-width: 0` 才不会溢出。现有 `.content-layout` 已经这样写，把它升格为全局规则。

### A4.5 断点：11 个 → 4 档（Q3）

| 令牌 | 值 | 含义 | 吸收的旧断点 |
|---|---|---|---|
| `--ds-bp-sm` | **640px** | 移动 → 单列；页边距 24→16；导航进抽屉 | 420、460、520、600 |
| `--ds-bp-md` | **820px** | 平板 → 两栏折叠；后台侧栏变覆盖式抽屉 | 720、760、820 |
| `--ds-bp-lg` | **1020px** | 小桌面 → 侧栏可收起；图表降列；前台侧栏隐藏 | 980、1020 |
| `--ds-bp-xl` | **1180px** | 桌面满宽 | 1180 |

> **CSS 变量不能用于 `@media`**，所以 `--ds-bp-*` 只是**唯一真源的机器可读登记**（供 `tokens.json` / 文档一致性校验），实际写法必须用字面量：
> ```css
> @media (max-width: 640px) { /* ... */ }
> ```
> 这是本规范唯一一处「令牌不可直接消费」的例外，登记在 D4 评审约定里。
> **为什么 4 档够用**：11 个断点里，420/460/520/600 全部落在「手机竖屏到横屏」区间，实际只影响字号与内距这两件事，用 640 一档 + 流式字号（A3.3）就能覆盖；720/760 与 820 的差异只有 60px，不构成独立布局变化。

---

## A5 圆角阶梯

| 令牌 | 值 | 用途 | 实测归并 |
|---|---|---|---|
| `--ds-radius-xs` | **6px** | 徽标、Tag（元素高 ≤24px） | 4/5/6/7px |
| `--ds-radius-sm` | **8px** | 内嵌控件：菜单项、kbd、极小按钮 | 8px×11、9px×14 |
| `--ds-radius-md` | **10px** | **控件基准**：按钮、输入、chip、移动导航项 | **10px×21**、11px |
| `--ds-radius-lg` | **12px** | 中等容器：分页组、Toast、内嵌面板 | **12px×16**、14px |
| `--ds-radius-xl` | **16px** | **卡片基准**：文章卡、统计卡、panel（= 旧 `--radius`） | 16px、15px |
| `--ds-radius-2xl` | **22px** | 强调容器：feature 卡、轮播、大面板 | **18px×10**、20px、22px、24px |
| `--ds-radius-3xl` | **28px** | 仅 Modal / 移动端全屏容器 | 26px、28px |
| `--ds-radius-pill` | `999px` | 胶囊：State Pill、filter chip、switch | 999px×21 |
| `--ds-radius-circle` | `50%` | 正圆：图标按钮、头像、圆点 | 50%×25 |

**为什么步长是 +2 / +2 / +2 / +4 / +6 / +6（加速）**

- 小尺寸（6→12）：用户视线停在控件细节上，+2px 是能感知的最小变化；步长过大（如 6→10→16）会让「按钮」和「卡片」看起来像两套设计。
- 大尺寸（12→22→28）：容器越大，圆角相对边长越小越显得「尖」。若继续 +2，24px 的 Modal 圆角在 760px 宽的容器里几乎不可见，会与 16px 卡片分不出层级。

**嵌套规则（A5.2）**

```
内圆角 = 外圆角 − 内外之间的 padding，且不小于 radius-xs (6px)
```

例：卡片 `radius-xl (16px)` + 内距 `space-16 (16px)`，内含按钮 → 按钮圆角应为 `16 − 16 = 0`，低于下限 → **取 `radius-xs (6px)`**，视觉上内层更「方正」是对的。若内距为 `space-8`，则按钮圆角取 `16 − 8 = 8px`，正好 = `radius-sm`。

**约束**：`pill` 与 `circle` 不参与嵌套计算，它们是「形状」不是「圆角」。

---

## A6 阴影与层级

### A6.1 Elevation 4 级（替代 9 处一次性硬编码）

| 令牌 | 浅色 | 深色 | 用途 |
|---|---|---|---|
| `--ds-shadow-e0` | `none` | `none` | 平面元素 |
| `--ds-shadow-e1` | `0 1px 2px rgba(41,43,42,.05)` | `0 1px 2px rgba(0,0,0,.32)` | 微抬升：可点列表项 hover、chip |
| `--ds-shadow-e2` | `0 6px 16px rgba(41,43,42,.06)` | `0 6px 16px rgba(0,0,0,.36)` | 轻浮：下拉、Popover 内层 |
| `--ds-shadow-e3` | `0 14px 38px rgba(41,43,42,.07)` | `0 14px 38px rgba(0,0,0,.34)` | **卡片主阴影**（= 旧 `--shadow`，14 处引用原样保留） |
| `--ds-shadow-e4` | `0 24px 60px rgba(41,43,42,.14)` | `0 24px 60px rgba(0,0,0,.48)` | **顶层浮层**：Modal / Dropdown / Popover（见 A2.1 约束） |

**为什么 e3 保留 `0 14px 38px .07` 原值**：它是全站 14 处引用的主力阴影，且「大模糊、低不透明」正是「柔和墨色」的性格。改它就是改品牌（K1 违规）。e1/e2 是为它补的低位阶梯，e4 是为它补的高位。

**为什么 e4 的模糊从 38 跳到 60 而不取 48**：48px 与 38px 的视觉差在浅色底上只有约 4% 的扩散差异，不足以传达「这是一个模态」。60px 配合 0.14 的不透明度，才能同时做到「大范围柔化」与「不产生硬边」。

### A6.2 `--shadow-accent` 的使用边界

**允许**：`--ds-btn-primary` 的默认态（唯一）。

**禁止**：
- 主按钮的 hover / active / focus 态（会与位移叠加，产生「双重动」）。
- 任何非主 CTA 元素。
- 深色主题下大面积色块（会形成发光感，破坏「安静」）。

理由：品牌只有「一点红」，阴影也只该有「一点红」。全站只出现 1 处 accent 阴影，才叫克制。

### A6.3 z-index 阶梯（M9）

| 令牌 | 值 | 归属 |
|---|---|---|
| `--ds-z-below` | `-1` | 背景装饰层 |
| `--ds-z-base` | `0` | 文档流 |
| `--ds-z-inset` | `2` | 组件内相对抬高（轮播箭头、图上控件） |
| `--ds-z-sticky` | `20` | 次级吸顶（文章目录卡） |
| `--ds-z-header` | `30` | 顶栏（`.site-header` / `.admin-topbar`） |
| `--ds-z-scrim-local` | `35` | 局部遮罩（后台移动侧栏后的 `.admin-overlay`） |
| `--ds-z-sidebar` | `40` | 后台侧栏 |
| `--ds-z-dropdown` | `50` | 下拉菜单 / 气泡浮层 |
| `--ds-z-toast` | `60` | Toast |
| `--ds-z-scrim` | `70` | 全局模态遮罩 |
| `--ds-z-modal` | `80` | Modal 面板 |
| `--ds-z-tooltip` | `90` | Tooltip（须能浮于 Modal 之上） |
| `--ds-z-skip` | `100` | 跳转链接（无障碍最高优先） |

**规则**
1. 相邻档位间距 ≥10，给「临时插入一层」留空间（如拖拽占位层）。
2. **层级顺序即语义顺序**：Toast(60) 在遮罩(70)之下，这是有意的——模态打开时新 Toast 不应盖在遮罩上，否则用户无法判断它属于哪一层。现有代码的 60/70/80/90 已经是这个顺序，规范只是给它命名。
3. 禁止出现非本表值的 `z-index`。需要新层请先加令牌。

---

## A7 动效

### A7.1 时长：7 值 → 4 档

| 令牌 | 值 | 实测归并 | 用途 |
|---|---|---|---|
| `--ds-duration-fast` | **140ms** | 140 | 颜色、描边、位移微反馈（hover、focus） |
| `--ds-duration-base` | **180ms** | 160、180、200 | **默认**：背景色、transform、border |
| `--ds-duration-slow` | **260ms** | 220、240 | 浮层进出、侧栏收起、主题切换 |
| `--ds-duration-enter` | **420ms** | 420、600 | **唯一例外**：内容入场动画（轮播换页） |

> **为什么 base 取 180ms 而不是 200ms**：180ms 是实测主力（26 处），改到 200ms 要动 26 处且视觉无收益；同时 180ms < 200ms 的「感知等待阈值」，任何交互都不会让人觉得在等。
> **为什么从 7 值收敛到 4 而不是 3**：140/180 是「反馈」与「过渡」两个不同感知类别，合并会让 hover 显得迟钝或让浮层显得仓促。而 `enter`（420ms）是唯一的大幅位移动画，物理上无法压到 300ms 以内（会被感知为「跳」），必须独立成档。

### A7.2 缓动：唯一主缓动 + 2 个受控例外

| 令牌 | 值 | 用途 |
|---|---|---|
| `--ds-ease` | `cubic-bezier(.16, 1, .3, 1)` | **主缓动**，全站默认（快出慢收，柔和回弹） |
| `--ds-ease-in-out` | `cubic-bezier(.4, 0, .2, 1)` | 对称过渡：透明度、遮罩淡入淡出 |
| `--ds-ease-out` | `cubic-bezier(.22, 1, .36, 1)` | 单向出场：Toast 滑入、Tooltip 出现 |

**禁止**：`ease`、`ease-in`、`linear`（除进度条与 loading 旋转）。理由：`linear` 的机械感与「温润」直接冲突；`ease` 的默认曲线在短时长下几乎看不出区别，等于没有设计。

### A7.3 `prefers-reduced-motion` 策略

现有 2 处 media query 保留。同时**令牌层统一降级**，让新增组件自动跟随：

```css
@media (prefers-reduced-motion: reduce) {
  :root, :root:root {
    --ds-duration-fast: 1ms;
    --ds-duration-base: 1ms;
    --ds-duration-slow: 1ms;
    --ds-duration-enter: 1ms;
  }
}
```

> 这样任何写 `transition: background-color var(--ds-duration-base) var(--ds-ease)` 的组件，在降级模式下自动变成 1ms，**不需要为每个新组件写一遍 media query**。这是把「无障碍」写进令牌而不是写进每个组件的关键做法。

---

## A8 图标

### A8.1 尺寸：4 种混用 → 4 档（命名化）

| 令牌 | 值 | 用途 |
|---|---|---|
| `--ds-icon-xs` | **16px** | 表格行内、文字旁的内联图标（原 17px） |
| `--ds-icon-sm` | **18px** | **默认**：导航项、按钮内图标（原 18/19px） |
| `--ds-icon-md` | **20px** | 顶栏工具按钮、区块标题前图标（原 20px） |
| `--ds-icon-lg` | **24px** | 空态插画、独立大图标 |

> 实测 17/18/19/20 四值中，18 与 19 的视觉差异在 36px 按钮（md 档）里**完全不可辨**。17→16、19→18 是向下取整（图标宁小勿大，因为在容器里偏大会显得笨）。

### A8.2 描边：8 种 → 1.8 统一

```css
/* 图标基线（所有内联 svg） */
.ds-icon {
  width: var(--ds-icon-sm);
  height: var(--ds-icon-sm);
  flex: none;
  fill: none;
  stroke: currentColor;
  stroke-width: var(--ds-icon-stroke);   /* 1.8 */
  stroke-linecap: round;
  stroke-linejoin: round;
}
```

| 旧描边 | 次数 | 处理 |
|---|---|---|
| 1.8 | 14 | **事实标准，升格为唯一值** |
| 1 / 1.5 / 1.6 | 8 | → 1.8 |
| 1.7 | 2 | → 1.8 |
| 1.9 | — | → 1.8 |
| 2 | 5 | → 1.8（轮播箭头等；2.0 在 18px 图标上偏重） |
| 2.5 | 2 | → 1.8（**例外**：仅 ≤14px 的极小图标可用 `--ds-icon-stroke-thin` 1.5 做光学补偿） |

> **为什么是 1.8 而不是 1.5 或 2.0**：1.8 是实测事实标准（×14），且落在「1.75–2.0」这个在 18–20px 尺寸下视觉重量最均衡的区间。1.5 在 20px 图标上显得虚，2.0 在 16px 图标上会糊住转折点。

### A8.3 图标与文字的对齐

```css
/* 唯一写法 */
.ds-inline-icon { display: inline-flex; align-items: center; gap: var(--ds-icon-gap); }
```

`--ds-icon-gap: 8px` 收敛原 8/9/10/11/12 五个值。**禁止用 `vertical-align`** 对齐图标——中文字形的基线随字号变化，`vertical-align` 在三语下会各自偏移，`inline-flex + center` 是唯一稳定解。

---

# B · 核心组件规范

## B.0 三语安全基线（所有组件共用，K3 强制）

日文/英文相对中文膨胀 1.3–1.6×。以下 6 条对**每一个含文字的容器**生效：

| # | 规则 | 反例 → 正例 |
|---|---|---|
| 1 | 禁止 `width: <固定px>` 于含文字的容器 | `width: 120px` → `min-width: 120px` |
| 2 | 按钮用 `min-width` + 左右 padding，不用定宽 | `.button { min-width: 88px; padding: 0 18px; }` |
| 3 | flex 容器默认 `flex-wrap: wrap`（除导航条等确定不换行的） | 按钮组、表单行、工具条 |
| 4 | flex 子项含文字时**必须** `min-width: 0` | 否则长日文撑破父容器 |
| 5 | `white-space: nowrap` 只允许用于「≤3 个汉字且非关键操作」 | 状态 pill ✅、删除按钮 ❌ |
| 6 | 主键列/关键操作**禁止** `text-overflow: ellipsis` | 文章标题、用户姓名 → 用 `overflow-wrap: anywhere` |

**统一兜底样式**（建议加入 base，不改变现有 DOM）：

```css
.ds-text-safe {
  min-width: 0;
  overflow-wrap: anywhere;   /* 比 break-word 更严格，对日文长串有效 */
  word-break: normal;
  line-break: strict;        /* 中日文断行规则 */
}
```

---

## B1 Button

### 变体 × 尺寸

| 变体 | 令牌组合（与活文档 `.ds-btn[data-variant]` 逐项对应） | 用在哪 |
|---|---|---|
| primary | bg `--ds-btn-primary-bg` · hover `--ds-btn-primary-bg-hover` · ink `--ds-btn-primary-ink` · shadow `--ds-btn-primary-shadow` | 每个视图**最多 1 个** |
| secondary | bg `--ds-btn-secondary-bg` · ink `--ds-btn-secondary-ink` · border `--ds-btn-secondary-border` · hover border `--ds-btn-secondary-border-hover` | 次要操作、取消 |
| ghost | ink `--ds-btn-ghost-ink` · hover ink `--ds-btn-ghost-ink-hover` · hover bg `--ds-btn-ghost-bg-hover` | 工具条、表格行内动作 |
| danger | bg `--ds-btn-danger-bg` · ink `--ds-btn-danger-ink` · hover `--ds-btn-danger-bg-hover` | 删除、清空（**前后台统一**，前台原缺失） |
| link | ink `--ds-color-accent` · hover 加下划线 | 内联跳转（`.text-link`、`.more-link`） |
| icon | `--ds-radius-circle` · 尺寸 36×36 | 顶栏工具、轮播箭头 |

> **为什么变体用组件令牌而不是语义令牌**：`--ds-btn-secondary-bg` 与 `--ds-color-bg-surface` 当前指向同一个值，但它们回答不同问题——前者是「次要按钮的底是什么」，后者是「卡片面是什么」。若某天次要按钮需要比卡片面亮一档，改组件令牌一处即可，不必去动所有卡片。**组件令牌的价值不是"多一层"，而是"留一个不必牵动全局的改法"。**

| 尺寸 | 高 | 横向内距 | 字号 |
|---|---|---|---|
| sm | `--ds-btn-height-sm` **32px** | `--ds-btn-padding-sm`（= `--ds-space-12`） | `--ds-btn-font-sm` 13px |
| md | `--ds-btn-height-md` **36px** | `--ds-btn-padding-md`（= `--ds-space-12`） | `--ds-btn-font-md` 14px |
| lg | `--ds-btn-height-lg` **40px** | `--ds-btn-padding-lg`（= `--ds-space-14`） | `--ds-btn-font-lg` 16px |

### 状态集（6 态，全部必须实现）

| 状态 | 规则 |
|---|---|
| default | 见上表 |
| hover | primary: bg→`accent-hover`；secondary: border→`border-strong`, bg→`bg-raised`；统一 `translateY(-1px)` + `--ds-duration-fast` |
| active | `translateY(0) scale(0.985)` |
| focus-visible | `outline: var(--ds-focus-width) solid var(--ds-color-focus-ring); outline-offset: var(--ds-focus-offset);` |
| **disabled**（M1 新增） | `opacity: var(--ds-btn-disabled-opacity)` **+** `cursor: not-allowed` **+** `pointer-events` 保留（便于触发 `title` 说明原因） |
| **loading**（M1 新增） | 左侧 16px spinner + 文字换为「处理中…」+ `aria-busy="true"` + `disabled` 语义（但保留可见对比度） |

```css
.ds-btn { min-height: var(--ds-btn-height-md); min-width: 88px; display: inline-flex;
  align-items: center; justify-content: center; gap: var(--ds-btn-gap);
  padding-inline: var(--ds-btn-padding-md); border: 1px solid transparent;
  border-radius: var(--ds-btn-radius); font-size: var(--ds-btn-font-md);
  font-weight: var(--ds-btn-weight); line-height: 1; cursor: pointer; white-space: normal;
  transition: background-color var(--ds-duration-base) var(--ds-ease),
              border-color var(--ds-duration-base), transform var(--ds-duration-fast) var(--ds-ease),
              box-shadow var(--ds-duration-base); }
.ds-btn:focus-visible { outline: var(--ds-focus-width) solid var(--ds-color-focus-ring);
  outline-offset: var(--ds-focus-offset); }
.ds-btn:disabled { opacity: var(--ds-btn-disabled-opacity); cursor: not-allowed; }
.ds-btn:disabled:hover { transform: none; }
.ds-btn[data-loading="true"] { cursor: progress; }
```

### 深浅色 / 三语容错 / 使用边界

- **深浅色**：全部消费语义令牌，零额外代码。primary 在深色下自动变成浅珊瑚 + 深褐文字（7.57:1）。
- **三语容错**：`min-width: 88px` + `padding-inline` + `white-space: normal`（关键操作不截断）。日文「保存して公開」在 md 尺寸下会自动横向生长而不断字。
- **使用边界**：primary 每屏 ≤1 个；同屏出现两个 primary 时，改为「primary + secondary」；破坏性操作永远用 danger，不用 primary 加红字。

---

## B2 Input / Select / Textarea

### 尺寸

| 尺寸 | 高 | 字号 | 场景 |
|---|---|---|---|
| sm | `--ds-input-height-sm` **32px** | `--ds-text-sm` | 表格内联编辑、工具栏筛选 |
| md | `--ds-input-height-md` **36px** | `--ds-text-md` | **默认**：登录、编辑器、设置 |
| lg | `--ds-input-height-lg` **40px** | `--ds-text-lg` | 搜索框、首屏表单 |

横向内距统一为 `--ds-input-padding-x` = `--ds-space-12`（原 `space-14`）。**高度与横向内距分开表达**：高度由 `height` 令牌直接给出（遵守 A4 的「禁止 padding + 文字盒反推高度」），内距只管左右留白。

### 状态集

| 状态 | 表现 |
|---|---|
| default | bg `--ds-color-bg-input` · border `--ds-color-border-input` · radius `--ds-radius-md` |
| hover | border → `--ds-color-border-strong` |
| focus | border → `--ds-color-border-focus` + `box-shadow: 0 0 0 3px var(--ds-color-focus-halo)`（双信号：描边变红 + 柔和光晕） |
| invalid | border → `--ds-input-invalid-border`（= `--ds-color-danger`）+ `aria-invalid="true"` + 下方 `--ds-field__error` |
| disabled（M1） | bg → `--ds-color-surface-disabled` · ink → `--ds-color-ink-disabled` · border → `--ds-color-border-disabled` · `cursor: not-allowed` |
| readonly | 同 disabled 的底色，但 ink 保持 `--ds-color-ink`（内容可读可复制） |
| **loading** | 右侧 spinner 18px，`aria-busy="true"` |

### 变体

| 变体 | 说明 |
|---|---|
| 前置图标 | `.ds-input-group`：icon（`--ds-icon-sm`，`--ds-color-ink-tertiary`）+ input，图标用 `position: absolute; left` 跟随 `--ds-input-padding-x`，input `padding-left: calc(var(--ds-input-padding-x) + var(--ds-icon-sm) + var(--ds-space-8))` |
| 后置 `kbd` | 搜索框快捷键提示，`--ds-radius-xs` + `--ds-text-2xs` |
| 前后缀 | 前缀（如 `zhijian.com/`）用 `--ds-color-bg-sunken` 底 + `--ds-color-ink-secondary` 字（**不可用 tertiary**，sunken 底 4.38 不达标），不参与输入 |
| 密码可见切换 | icon 按钮 36×36，`aria-pressed` 标记状态 |
| Textarea | `min-height: 120px` + `resize: vertical`（**禁止 `resize: horizontal`**，会撑破栅格） |
| Select | 原生 `<select>` + `appearance: none` + 自绘箭头（18px，`--ds-icon-sm`）；**不要自建下拉面板**（无障碍成本极高，见 B16） |

```css
.ds-input {
  height: var(--ds-input-height-md); width: 100%; min-width: 0;   /* K3 支柱 */
  padding-inline: var(--ds-input-padding-x);
  border: 1px solid var(--ds-input-border); border-radius: var(--ds-input-radius);
  background: var(--ds-input-bg); color: var(--ds-input-ink);
  font-size: var(--ds-text-md); font-family: inherit;
  transition: border-color var(--ds-duration-base), box-shadow var(--ds-duration-base);
}
.ds-input::placeholder { color: var(--ds-input-placeholder); }
.ds-input:focus-visible {
  outline: none;                                  /* 用双层描边替代 outline，视觉更安静 */
  border-color: var(--ds-input-border-focus);
  box-shadow: 0 0 0 3px var(--ds-color-focus-halo);
}
.ds-input:disabled { background: var(--ds-color-surface-disabled);
  color: var(--ds-color-ink-disabled); border-color: var(--ds-color-border-disabled);
  cursor: not-allowed; }
```

### 使用边界
- 输入框必须配 `label`（A2.5 例外条款的前置条件）。`placeholder` 写示例，不写要求。
- 单行输入不要用 `textarea` 模拟（回车行为会错）。

---

## B3 Checkbox / Radio / Switch（M7 原生控件裸奔）

现状：`radio` 全库 0 处自定义、`file` 0 处、`checkbox` 仅 1 处，其余靠 `.check-chip` / `.perm-check` / `.role-check` 各自手写。规范统一为一个基元 + 两种外观。

### 结构（不改 DOM 语义）

```html
<label class="ds-check">
  <input type="checkbox" class="ds-check__input" />
  <span class="ds-check__box" aria-hidden="true"></span>
  <span class="ds-check__label">启用评论审核</span>
</label>
```

```css
/* 关键：原生 input 视觉隐藏但保留可访问性（不是 display:none） */
.ds-check__input { position: absolute; opacity: 0; width: 1px; height: 1px; }
.ds-check__box {
  width: 18px; height: 18px; flex: none;
  border: 1.5px solid var(--ds-color-border-strong);
  border-radius: var(--ds-radius-xs);
  background: var(--ds-color-bg-raised);
  display: grid; place-items: center;
  transition: background-color var(--ds-duration-fast), border-color var(--ds-duration-fast);
}
.ds-check__input:checked + .ds-check__box {
  background: var(--ds-color-accent); border-color: var(--ds-color-accent);
}
.ds-check__input:checked + .ds-check__box::after {
  content: ""; width: 9px; height: 5px;
  border-left: 1.8px solid var(--ds-color-on-accent);
  border-bottom: 1.8px solid var(--ds-color-on-accent);
  transform: rotate(-45deg) translate(1px, -1px);
}
.ds-check__input:focus-visible + .ds-check__box {
  outline: var(--ds-focus-width) solid var(--ds-color-focus-ring);
  outline-offset: var(--ds-focus-offset);
}
.ds-check__input:disabled + .ds-check__box {
  background: var(--ds-color-surface-disabled);
  border-color: var(--ds-color-border-disabled);
}
.ds-check { display: inline-flex; align-items: flex-start; gap: var(--ds-space-10);
  min-width: 0; cursor: pointer; }
.ds-check__label { min-width: 0; overflow-wrap: anywhere; font-size: var(--ds-text-md);
  line-height: var(--ds-leading-normal); }
```

### 三种控件的分工

| 控件 | 语义 | 何时用 | 何时不用 |
|---|---|---|---|
| Checkbox | 多选 / 独立开关 | 权限矩阵、批量选择、同意条款 | 立即生效的单一设置 |
| Radio | 单选（≤5 项） | 文章状态、角色选择 | >5 项 → 用 Select |
| Switch | **立即生效**的布尔开关 | 用户启用/停用、评论审核开关 | 需要「保存」按钮才生效的场景（用 Checkbox） |

> **Switch 与 Checkbox 的分界是「是否需要提交」**，不是视觉偏好。现有 `.status-switch` / `.rbac-switch` 语义混乱的根源就是没有这条规则。`aria-checked` / `role="switch"` 只用于 Switch。

### 文件上传（补齐 `file`）

```css
.ds-file-input { position: absolute; opacity: 0; width: 1px; height: 1px; }
.ds-upload { display: grid; gap: var(--ds-space-8); min-width: 0; }
.ds-upload__dropzone {
  display: grid; place-items: center; gap: var(--ds-space-8);
  padding: var(--ds-space-32) var(--ds-space-24);
  border: 1.5px dashed var(--ds-color-border-strong);
  border-radius: var(--ds-radius-lg);
  background: var(--ds-color-bg-sunken);
  color: var(--ds-color-ink-secondary);
  text-align: center; cursor: pointer;
  transition: border-color var(--ds-duration-base), background-color var(--ds-duration-base);
}
.ds-upload__dropzone:hover,
.ds-upload__dropzone[data-dragover="true"] {
  border-color: var(--ds-color-accent); background: var(--ds-color-accent-subtle);
}
/* 进度态（M2）：用原生 <progress> + accent 色，避免自绘 */
.ds-upload__progress { width: 100%; height: 6px; accent-color: var(--ds-color-accent);
  border-radius: var(--ds-radius-pill); }
```

---

## B4 Form Field（label / help / error / counter）

现状：前后台各自命名 `.field` `.field-group` `.field-error` `.field-hint` `.field-note`，且 hint 与 note 语义重叠。

### 统一结构（4 个槽位，不多不少）

```
.ds-field
├── .ds-field__label     必填标记 *  / 可选说明（右浮动）
├── .ds-field__control   input / select / textarea / 复合控件
├── .ds-field__hint      辅助说明（灰色，常驻）      ← 合并旧 .field-note
└── .ds-field__error     校验错误（红色，仅出错时出现，aria-live="polite"）
```

| 旧类名 | 新槽位 | 处理 |
|---|---|---|
| `.field` / `.field-group` | `.ds-field` | 同名合并 |
| `.field-label-row` | `.ds-field__label` | 内联 flex，右侧放「可选/字数」 |
| `.field-hint` | `.ds-field__hint` | 常驻灰字 |
| `.field-note`（admin） | `.ds-field__hint` | 语义重复，合并 |
| `.field-error` | `.ds-field__error` | 出现时 hint 隐藏 |

```css
.ds-field { display: grid; gap: var(--ds-space-6); min-width: 0; }
.ds-field__label {
  display: flex; align-items: baseline; justify-content: space-between;
  gap: var(--ds-space-8); flex-wrap: wrap;             /* K3：长日文标签自动换行 */
  font-size: var(--ds-text-sm); font-weight: var(--ds-weight-semibold);
  color: var(--ds-color-ink);
}
.ds-field__hint { font-size: var(--ds-text-xs); color: var(--ds-color-ink-tertiary);
  line-height: var(--ds-leading-normal); min-width: 0; overflow-wrap: anywhere; }
.ds-field__error { font-size: var(--ds-text-xs); color: var(--ds-color-danger-ink);
  display: flex; align-items: flex-start; gap: var(--ds-space-6); min-width: 0; }
.ds-field__error::before { content: "!"; flex: none; font-weight: 700; }
```

**规则**
1. `label` 永远存在（可 `sr-only`），`placeholder` 不承担标识职责（A2.5）。
2. `hint` 与 `error` **不同时出现**：出错时用 `error` 替换 `hint`，避免两行灰红文字挤在一起。
3. 字数计数放 `label` 右侧，`--ds-text-xs` + `ink-tertiary`，超限时变 `danger-ink`。
4. 表单级错误汇总：`role="alert"` + `danger-surface` 背景，列出全部字段名（可点击聚焦）。

---

## B5 Modal（统一基元，替代 3 套遮罩 + 2 套对话框）

### 现状与目标

| 现状 | 位置 | z-index | 遮罩 | 处理 |
|---|---|---|---|---|
| `.admin-overlay` | 后台移动侧栏 | 35 | `.4` | → 保留为**局部遮罩** `--ds-z-scrim-local`，**不属于 Modal** |
| `.mp-backdrop` + `.mp-dialog` | 后台媒体选择 | 80 | `.5` | → 迁移到 `.ds-modal` |
| `.um-backdrop` + `.um-dialog` | 后台用户管理 | 90 | `.5` | → 迁移到 `.ds-modal` |
| 内联复核面板 | 后台 review | — | 无 | → 保留（不是对话框，是主内容切换，符合语义） |

### 结构（一次写对，三处复用）

```html
<div class="ds-modal" role="dialog" aria-modal="true" aria-labelledby="m-title" hidden>
  <div class="ds-modal__scrim" data-close></div>
  <div class="ds-modal__panel" data-size="md">
    <header class="ds-modal__head">
      <h2 class="ds-modal__title" id="m-title">选择媒体</h2>
      <button class="ds-modal__close" aria-label="关闭">✕</button>
    </header>
    <div class="ds-modal__body"><!-- 内容，可滚动 --></div>
    <footer class="ds-modal__foot">
      <button class="ds-btn" data-variant="secondary" data-close>取消</button>
      <button class="ds-btn" data-variant="primary">确认</button>
    </footer>
  </div>
</div>
```

```css
.ds-modal { position: fixed; inset: 0; z-index: var(--ds-z-modal);
  display: grid; place-items: center; padding: var(--ds-space-20); }
.ds-modal__scrim { position: absolute; inset: 0;
  background: var(--ds-modal-scrim); backdrop-filter: blur(3px); }
.ds-modal__panel {
  position: relative; display: flex; flex-direction: column;
  width: 100%; max-width: var(--ds-modal-width-md);
  max-height: min(90vh, 900px);
  background: var(--ds-modal-bg); border: 1px solid var(--ds-modal-border);
  border-radius: var(--ds-modal-radius); box-shadow: var(--ds-modal-shadow);
  overflow: hidden;
}
.ds-modal__head { display: flex; align-items: flex-start; justify-content: space-between;
  gap: var(--ds-space-16); padding: var(--ds-space-20) var(--ds-space-24);
  border-bottom: 1px solid var(--ds-color-border-subtle); flex-wrap: wrap; }
.ds-modal__title { margin: 0; font-size: var(--ds-text-xl); line-height: var(--ds-leading-snug);
  min-width: 0; overflow-wrap: anywhere; }
.ds-modal__body { padding: var(--ds-modal-padding); overflow-y: auto; min-height: 0; }
.ds-modal__foot { display: flex; justify-content: flex-end; gap: var(--ds-space-12);
  padding: var(--ds-space-16) var(--ds-space-24);
  border-top: 1px solid var(--ds-color-border-subtle); flex-wrap: wrap; }

/* 移动端全屏 */
@media (max-width: 640px) {
  .ds-modal { padding: 0; }
  .ds-modal__panel { max-width: none; max-height: 100vh; height: 100%; border-radius: 0; }
}
```

### 尺寸档

| 档 | 宽 | 用途 |
|---|---|---|
| sm | `--ds-modal-width-sm` 420px | 确认对话框、简单表单 |
| md | `--ds-modal-width-md` 560px | **默认**：媒体选择、用户编辑 |
| lg | `--ds-modal-width-lg` 760px | 复杂表单、预览 |

内容区纵向内距为 `--ds-modal-padding`（= `--ds-space-20`），头部/底部横向内距仍为 `--ds-space-24`——**内容区比头部更紧**，因为内容常有多行表单，头部只有一行标题。

### 行为契约（必须实现，否则不算合规 Modal）

| 项 | 要求 |
|---|---|
| 焦点陷阱 | 打开时焦点移入首个可聚焦元素；Tab 循环在 panel 内 |
| Esc | 关闭（`keydown.escape`）；破坏性确认框也允许 Esc = 取消 |
| 滚动锁 | 打开时 `html { overflow: hidden }`（或 `body`），关闭时还原 |
| 焦点归还 | 关闭后焦点回到触发按钮 |
| 遮罩点击 | 非破坏性可关；破坏性确认框**不可**点遮罩关闭 |
| 移动端 | ≤640px 全屏，圆角归 0，`padding` 归 0 |

### 三语容错
标题 `overflow-wrap: anywhere`；按钮区 `flex-wrap: wrap`（日文两个按钮可能换行，这是正确行为，不是缺陷）；`max-height: 90vh` 保证长内容可滚。

### 使用边界
- **不要用 Modal 承载超过 3 步的流程**（改用独立视图）。
- **不要用 Modal 做筛选面板**（那是 Drawer 的场景，本期不做，见 B18）。
- 同一时刻只允许 1 个 Modal。

---

## B6 Toast

现状：前台有 `.notice`，后台**完全没有**（M6）。统一为一个实现，前后台共用。

```css
.ds-toast-region { position: fixed; z-index: var(--ds-z-toast);
  left: 50%; bottom: var(--ds-space-24); transform: translateX(-50%);
  display: grid; gap: var(--ds-space-8); width: max-content;
  max-width: min(var(--ds-toast-max-width), calc(100% - var(--ds-space-32)));
  pointer-events: none; }
.ds-toast {
  display: flex; align-items: flex-start; gap: var(--ds-space-10);
  padding: var(--ds-space-12) var(--ds-space-18);
  background: var(--ds-toast-bg); color: var(--ds-toast-ink);
  border-radius: var(--ds-toast-radius); box-shadow: var(--ds-toast-shadow);
  font-size: var(--ds-text-md); line-height: var(--ds-leading-normal);
  min-width: 0; overflow-wrap: anywhere;              /* K3 */
  pointer-events: auto; animation: ds-toast-in var(--ds-duration-base) var(--ds-ease-out);
}
.ds-toast[data-tone="success"] { box-shadow: inset 3px 0 0 var(--ds-color-success-solid), var(--ds-toast-shadow); }
.ds-toast[data-tone="warning"] { box-shadow: inset 3px 0 0 var(--ds-color-warning-solid), var(--ds-toast-shadow); }
.ds-toast[data-tone="danger"]  { box-shadow: inset 3px 0 0 var(--ds-color-danger-solid),  var(--ds-toast-shadow); }
@keyframes ds-toast-in { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: none; } }
```

| 项 | 规则 |
|---|---|
| 位置 | 底部居中（沿用 `.notice` 现状，符合「安静」性格，不用右上角） |
| 时长 | 默认 4s；`danger` 6s；带操作按钮的 8s；hover 暂停计时 |
| 数量 | 最多同时 3 条，超出时最早的一条立即淡出 |
| 内容 | 一句话 + 可选 1 个操作（「撤销」）。**禁止放长文本** |
| 无障碍 | `role="status"` + `aria-live="polite"`；错误类用 `role="alert"` |
| 深浅色 | `bg: ink` / `ink: ink-inverse`，深色下自动反转（`#f3f4ef` 底 + `#151917` 字） |

**使用边界**：Toast 只报告「刚刚发生的事」，不做解释、不做引导。需要用户确认的一律用 Modal。

#### 语义色条的对比度实测与判据（双主题四色调）

> ⚠ **本条曾写过「3.04:1，刚好达标」——那个数是错的，已更正。** 实测 `success-solid #2f7d5b` 于 `ink #292b2a` 是 **2.85:1**，不达 3:1。反推可知 3.04 需要前景相对亮度 L=0.174，而 `#2f7d5b` 实际 L=0.160；最接近 3.04 的是 warning（3.15），怀疑当时量错了色对。**这不是小数点问题——3.04 跨过 3:1、2.85 没跨过，结论方向相反。**

| 色调 | 浅色（色条 on `#292b2a`） | 深色（色条 on `#f3f4ef`） |
|---|---|---|
| success `#2f7d5b` / `#6fcf9f` | 2.85 | **1.71** |
| danger `#b93d37` / `#ff9c92` | 2.57 | **1.82** |
| warning `#a06c11` / `#e8b95c` | 3.15 | **1.65** |
| info `#2b5c87` / `#a8d0f5` | 2.03 | **1.46** |

**判据：色条属「装饰性冗余」，不适用 SC 1.4.11。**

理由与 A2.6 对分隔线的判据完全同源：SC 1.4.11 管的是「识别组件所必需的视觉信息」。Toast 的语义由**三层冗余**承担——① `data-tone` 对应的**文字内容**（「已发布」/「删除失败」）、② 左侧可选**状态图标**、③ 色条。色条是**最弱的那一层**，去掉它语义依然完整。因此它不需要 3:1。

> **配套硬规则（必须同时成立）**：
> 1. **色条不得作为唯一语义信号**。任何只靠色条区分语气的 Toast 视为不合规——文字必须自己说清结果。
> 2. 色条宽度固定 `3px` 且用 `inset box-shadow` 实现（不占布局），**不得改成背景色块**——改成块状后它就变成"识别组件所必需的视觉信息"，1.4.11 立即适用，而 2.85/1.71 都不达标。
> 3. 文字对比由 `--ds-toast-ink` 承担（13.77:1 浅 / 16.05:1 深），与色条无关，这部分是达标的。

**为什么选「判为装饰」而不是「承认未达标 + 补偿」或「改令牌」**：改令牌要让色条在两种底色上都 ≥3:1——浅色需更亮的绿、深色需更暗的绿，两头都会动品牌色（K1 违规）；而「承认未达标」会新增一笔永久债务，却换不来任何实际可读性（因为语义本就不靠色条）。**唯一零令牌改动且逻辑自洽的路径，是承认它是冗余装饰并锁死"不得升格为唯一信号"。**

---

## B7 Tooltip（M4 新增）

现状：0 处。后台图标按钮（`.icon-action`）无文字说明时可用性缺失。

```css
.ds-tooltip {
  position: absolute; z-index: var(--ds-z-tooltip);
  max-width: var(--ds-tooltip-max-width); width: max-content;
  padding: var(--ds-tooltip-padding-y) var(--ds-tooltip-padding-x);
  background: var(--ds-tooltip-bg); color: var(--ds-tooltip-ink);
  border-radius: var(--ds-tooltip-radius);
  font-size: var(--ds-tooltip-font); line-height: var(--ds-leading-normal);
  overflow-wrap: anywhere;
  box-shadow: var(--ds-shadow-e2);
  pointer-events: none;
  opacity: 0; transform: translateY(-2px);
  transition: opacity var(--ds-duration-fast) var(--ds-ease-out),
              transform var(--ds-duration-fast) var(--ds-ease-out);
}
.ds-tooltip[data-open="true"] { opacity: 1; transform: none; }
/* 无 JS 兜底：用 title 属性 + aria-describedby 双保险，不依赖纯 CSS ::after */
```

| 项 | 规则 |
|---|---|
| 触发 | hover 延迟 400ms；focus 立即；离开延迟 100ms 消失 |
| 内容 | ≤ 1 行 20 字；超出换行但不超过 260px |
| 无障碍 | 触发器必须有 `aria-describedby`；Tooltip 内容不得是唯一信息来源 |
| 三语容错 | `width: max-content` + `max-width` + `overflow-wrap: anywhere`；**禁止定宽** |
| 使用边界 | **禁止**在 Tooltip 内放按钮或链接（指针一移就消失） |

---

## B8 Skeleton（M2 新增）

现状：`skeleton` 0 处、`progress` 0 处。后台大表格与媒体库无加载反馈。

```css
.ds-skeleton {
  background: var(--ds-skeleton-bg);
  border-radius: var(--ds-skeleton-radius);
  position: relative; overflow: hidden;
}
.ds-skeleton::after {
  content: ""; position: absolute; inset: 0;
  background: linear-gradient(90deg, transparent, var(--ds-skeleton-shine), transparent);
  transform: translateX(-100%);
  animation: ds-shimmer var(--ds-skeleton-duration) var(--ds-ease-in-out) infinite;
}
@keyframes ds-shimmer { to { transform: translateX(100%); } }
@media (prefers-reduced-motion: reduce) {
  .ds-skeleton::after { animation: none; opacity: .5; }
}
/* 尺寸与原元素对齐：表格行、卡片、文本行 */
.ds-skeleton--text  { height: 1em; width: 100%; }
.ds-skeleton--row   { height: 44px; margin-bottom: var(--ds-space-8); }
.ds-skeleton--card  { height: 180px; border-radius: var(--ds-radius-xl); }
.ds-skeleton--avatar{ width: 40px; height: 40px; border-radius: var(--ds-radius-circle); }
```

| 场景 | 用什么 | 为什么 |
|---|---|---|
| 首屏表格 / 列表加载 | Skeleton（保持行高结构） | 避免布局跳动（CLS） |
| 按钮提交 | 按钮内 spinner（B1 loading） | 局部反馈，不动布局 |
| 文件上传 | 原生 `<progress>` + `accent-color` | 有真实进度，无需自绘 |
| 图表加载 | Skeleton 尺寸 = 图表容器 | 保持版式 |

**规则**：Skeleton 的形状必须**预演真实内容的轮廓**（行数、列宽、头像位）。一个整块灰色矩形不算 Skeleton，只算「加载遮罩」。

---

## B9 Table

### 结构统一

| 旧类名 | 新类名 | 说明 |
|---|---|---|
| `.data-table` / `.ml-table` | `.ds-table` | 表格基元 |
| `.table-scroll` | `.ds-table__scroll` | 横向滚动容器（`overflow-x: auto`） |
| `.table-foot` | `.ds-table__foot` | 底部汇总/分页区 |
| `.table-toolbar` | `.ds-table__toolbar` | 顶部筛选/批量区 |
| `.bulk-bar` | `.ds-table__bulk` | 批量操作条（选中时从 toolbar 位置替换） |

### 密度两档（C3 白名单）

| 档 | 行高 | 字号 | 单元格内距 | 用在哪 |
|---|---|---|---|---|
| **默认** | ≈48px（随内距下调 8px） | `--ds-text-sm` 13px | **`space-8`** × `space-14` | 后台全部表格 |
| **dense** | 44px | `--ds-table-font-dense`（= `--ds-text-xs` 12px） | `space-8` × `space-12` | 仅：RBAC 权限矩阵、订阅者列表（>200 行） |

> **为什么只有这两处能用 dense**：降字号是可以的，但它是「漂移入口」。白名单必须写死，新增 dense 表格需要在评审中说明「行数规模」和「是否有行内操作」——有行内操作时不能 dense（12px 下按钮点击区不足 32px）。

```css
.ds-table { width: 100%; border-collapse: collapse; font-size: var(--ds-table-font); }
.ds-table th {
  background: var(--ds-table-header-bg); color: var(--ds-table-header-ink);
  text-align: left; font-weight: var(--ds-weight-semibold);
  font-size: var(--ds-text-xs); letter-spacing: 0.02em;
  padding: var(--ds-space-10) var(--ds-table-cell-padding-x);
  border-bottom: 1px solid var(--ds-table-border);
  white-space: nowrap;                    /* 表头可 nowrap（≤6 汉字） */
}
.ds-table td {
  padding: var(--ds-table-cell-padding-y) var(--ds-table-cell-padding-x);
  border-bottom: 1px solid var(--ds-table-border);
  vertical-align: middle; min-width: 0; overflow-wrap: anywhere;  /* K3 */
}
.ds-table tbody tr:hover { background: var(--ds-table-row-hover); }
.ds-table tbody tr[aria-selected="true"] { background: var(--ds-table-row-selected); }
.ds-table__scroll { overflow-x: auto; -webkit-overflow-scrolling: touch; }
```

### 状态

| 状态 | 实现 |
|---|---|
| 行 hover | `background: --ds-color-surface-hover` |
| 行选中 | `aria-selected="true"` + `--ds-color-surface-selected` + 首列 checkbox |
| 排序 | 表头按钮 + `aria-sort="ascending|descending|none"` + 18px 箭头 |
| 空 | **统一 `.ds-empty`**（见 B14），不再有 `.ml-empty` / `.user-empty` / `.rbac-empty` |
| 加载 | Skeleton 行（B8），保留表头 |
| 响应式 | ≤820px 转「卡片式行」：`td[data-label]::before` 显示字段名（现有 `.user-table` 的做法，升格为规范） |

### 响应式卡片化的标准写法

```css
@media (max-width: 820px) {
  .ds-table--stack thead { display: none; }
  .ds-table--stack tr { display: block; padding: var(--ds-space-14);
    border-bottom: 1px solid var(--ds-table-border); }
  .ds-table--stack td { display: flex; gap: var(--ds-space-12); padding: var(--ds-space-4) 0;
    border: 0; min-width: 0; }
  .ds-table--stack td::before {
    content: attr(data-label); flex: none; min-width: 72px;
    color: var(--ds-color-ink-tertiary); font-size: var(--ds-text-xs);
    font-weight: var(--ds-weight-semibold);
  }
}
```

> `min-width: 72px` 而不是固定 `width`：日文表头「公開ステータス」有 8 个字，固定宽度会截断，`min-width` 让它自然撑开并推到下一行。

---

## B10 Tabs

| 变体 | 用在哪 | 视觉 |
|---|---|---|
| **下划线型** `data-variant="underline"` | 前台内容切换（栏目 tab、账户 tab） | 文字 + 底部 2px accent 条 |
| **胶囊型** `data-variant="pill"` | 后台视图内切换（`.admin-tab`） | `bg-sunken` 容器 + 选中项 `bg-raised` + `shadow-e1` |
| **计数型** | 带数量角标（`.tab-count`） | 胶囊 + 右侧 `2xs` 计数 |

```css
.ds-tabs { display: flex; gap: var(--ds-space-4); min-width: 0;
  overflow-x: auto; scrollbar-width: thin; }         /* K3：日文标签多时横向滚动而非挤压 */
.ds-tab {
  flex: none; min-height: 40px; display: inline-flex; align-items: center;
  gap: var(--ds-space-8); padding-inline: var(--ds-space-14);
  border: 0; background: transparent; color: var(--ds-color-ink-secondary);
  font-size: var(--ds-text-md); font-weight: var(--ds-weight-medium);
  border-radius: var(--ds-radius-md); cursor: pointer; white-space: nowrap;
  transition: color var(--ds-duration-fast), background-color var(--ds-duration-fast);
}
.ds-tab[aria-selected="true"] { color: var(--ds-color-ink); font-weight: var(--ds-weight-semibold); }
.ds-tabs[data-variant="pill"] .ds-tab[aria-selected="true"] {
  background: var(--ds-color-bg-raised); box-shadow: var(--ds-shadow-e1); }
.ds-tabs[data-variant="underline"] .ds-tab[aria-selected="true"] {
  box-shadow: inset 0 -2px 0 var(--ds-color-accent); border-radius: 0; }
```

**规则**：Tab 数量 >6 时改用 Select（横向滚动是最后手段）。角色与键盘契约见下。

#### 键盘契约（P1-4 新增 · 声明 `role` 即承诺以下全部行为）

| 键 | 行为 |
|---|---|
| `Tab` | 只进入**当前选中**的 tab 一次（roving tabindex：选中项 `tabindex="0"`，其余 `tabindex="-1"`） |
| `ArrowLeft` / `ArrowRight` | 移动到相邻 tab，**同步**更新 `aria-selected` 与 `tabindex`，焦点跟随 |
| `Home` / `End` | 跳到第一个 / 最后一个 tab |
| `Enter` / `Space` | 手动激活模式下激活当前焦点 tab（自动激活模式下方向键即激活） |

DOM 必须同时具备：`role="tablist"` 在容器、`role="tab"` + `aria-selected` + `aria-controls` 在 tab、`role="tabpanel"` + `aria-labelledby` 在面板、`id` 一一对应。

> ⚠ **硬规则：未实现完整键盘行为前，不得声明 `role="tab"`。**
> 角色是**给读屏的承诺**，不是装饰。只加 `role="tab"` 而不加方向键，等于告诉读屏用户"这是标准 Tab 组件"，然后让他按方向键时毫无反应——**比不加 ARIA 更糟**，因为用户会以为是页面坏了而不是组件没做完。
> **本期未接 JS 时**：去掉 `role="tablist"/"tab"/"tabpanel"`，改用普通 `<button>` + 下划线样式，并在容器加 `aria-label`。视觉一样，语义诚实。

---

## B11 Badge / Tag / Status Pill（三者语义必须分离）

现状：7+ 个类名混用（`.nav-count` `.count-pill` `.sidebar-badge` `.admin-tag` `.role-badge` `.ml-type-badge` `.type-member` `.type-staff` `.role-builtin`）。规范按**语义**而非外观分三类：

| 类型 | 语义 | 外观 | 可点击 | 令牌 |
|---|---|---|---|---|
| **Tag** | 内容分类标记 | `--ds-badge-radius`（`radius-xs`）+ `--ds-badge-font`（`2xs`）+ aux 色 | 前台可（筛选）/ 后台不可 | `--ds-badge-radius` |
| **Badge** | 计数 / 身份标记 | 圆角 `radius-xs` 或 `pill`，`2xs` 字，中性或 aux 色 | 否 | `--ds-badge-*` |
| **Status Pill** | **状态** | 胶囊 `radius-pill` + 左侧 6px 圆点 + `xs` 字 | 否 | `--ds-pill-*` |

### 状态 → 色调正式映射表（解决「状态色语义冲突」— 需求摘要 I7 / 审计 I-01～I-09）

| 类名 | 语义 | 旧配色 | **新配色** | 令牌 |
|---|---|---|---|---|
| `.status-draft` | 草稿 | apricot（与 warning 混） | **neutral** | `bg-sunken` + `ink-secondary`（5.82:1）|
| `.status-pending` | 待审 | blue（与 reviewing 冲突） | **warning** | `warning-surface` + `warning-ink` |
| `.status-reviewing` | 审核中 | blue | **info** | `info-surface` + `info-ink` |
| `.status-published` | 已发布 | mint | **success** | `success-surface` + `success-ink` |
| `.status-approved` | 已通过 | mint | **success** | 同上 |
| `.status-active` | 启用 | mint | **success** | 同上 |
| `.status-inactive` | 停用 | page + muted | **neutral（描边型）** | `transparent` + `inset border-subtle` + `ink-secondary`（5.74:1）|
| `.status-rejected` | 已拒绝 | pink（与 spam 冲突） | **danger** | `danger-surface` + `danger-ink` |
| `.status-spam` | 垃圾 | pink（**未用 danger**） | **danger（实心）** | `danger-solid` + `on-danger-solid` |

> **三处语义冲突的解法**
> 1. `pending` vs `reviewing`：待审 = 等人处理（**warning**，需要人注意），审核中 = 正在处理（**info**，中性进展）。从蓝色拆到两族，运营一眼能分。
> 2. `rejected` vs `spam`：都用 danger 族（两者都是负面结果），但**形式不同**——`rejected` 是描边软底（可挽回，作者可修改重投），`spam` 是实心（终态，需人工解封）。用「重量」区分同色的两个状态，比再造一个色更克制。
> 3. `spam` 原先用 pink 而非 danger：pink 是"分类色"，用它表示负面状态会让 danger 语义失效。现归位。
> 4. `draft` 从 apricot 移出：apricot 现在是 warning 的 surface，再兼职「草稿」就是 M8 问题的重演。草稿的正确语义是「未完成」= 中性。

> **`--ds-pill-padding-y` 保持 `--ds-space-4`，不随本轮缩小**：基础层没有 `space-3`（A4.2 最小 2px 粒度，无 3px 档），为组件新增一个基础档会违反「只动组件层」的约束。pill 当前总高 = `4×2 + 12×1.4 ≈ 25px`（圆点不增高），已属紧凑档。

```css
.ds-pill {
  display: inline-flex; align-items: center; gap: var(--ds-space-6);
  padding: var(--ds-pill-padding-y) var(--ds-pill-padding-x);
  border-radius: var(--ds-badge-radius-pill);
  font-size: var(--ds-pill-font); font-weight: var(--ds-weight-semibold);
  line-height: 1.4; white-space: nowrap;          /* 状态名 ≤4 汉字，允许 nowrap */
}
.ds-pill::before {
  content: ""; width: var(--ds-pill-dot); height: var(--ds-pill-dot);
  border-radius: var(--ds-radius-circle); background: currentColor; flex: none;
}
.ds-pill[data-status="published"], .ds-pill[data-status="approved"], .ds-pill[data-status="active"] {
  background: var(--ds-color-success-surface); color: var(--ds-color-success-ink); }
.ds-pill[data-status="pending"] { background: var(--ds-color-warning-surface); color: var(--ds-color-warning-ink); }
.ds-pill[data-status="reviewing"] { background: var(--ds-color-info-surface); color: var(--ds-color-info-ink); }
.ds-pill[data-status="rejected"] { background: var(--ds-color-danger-surface); color: var(--ds-color-danger-ink); }
.ds-pill[data-status="spam"] { background: var(--ds-color-danger-solid); color: var(--ds-color-on-danger-solid); }
.ds-pill[data-status="spam"]::before { background: currentColor; }
.ds-pill[data-status="draft"] { background: var(--ds-color-bg-sunken); color: var(--ds-color-ink-secondary); }
.ds-pill[data-status="inactive"] { background: transparent;
  box-shadow: inset 0 0 0 1px var(--ds-color-border-subtle); color: var(--ds-color-ink-secondary); }
```

**使用边界**：Status Pill 只表示「一个对象当前处于哪个环节」。不要用它承载数量（那是 Badge）、不要用它做分类（那是 Tag）。三者同屏出现时，**形状必须不同**（pill 胶囊 / badge 小方角 / tag 小方角+可点），让用户不看字也能分辨。

#### 长文案策略：不换行 + `title` 补全（P1-7 定案）

Status Pill **强制 `white-space: nowrap`**。日文/英文超长时**缩写为单一名词**，完整词放 `title`：

```html
<span class="ds-pill" data-status="archived" title="アーカイブ済み">保管庫</span>
```

**为什么不放宽成换行**——理由要能被复用，不能只是"我觉得好看"：

1. 状态名是**枚举值**（published / draft / reviewed…），不是自由文案。枚举的候选集在编译期就固定，不存在"长到无法缩写"的情况。
2. 一旦允许换行，**同一排 pill 会高低不齐**（一个两行、一个一行），而 pill 的视觉价值恰恰是"同排等高、可横向扫读"。等高一旦破坏，整列状态的对比阅读就失效了。
3. 这与 A3.3「流式标题」的处理逻辑同源：**受控枚举用固定表达**，自由文案才需要弹性。把枚举也做成弹性的，等于放弃了枚举的可扫读性。

> **不要**为多语言把 pill 改成换行或 `overflow-wrap`。若某个语言的状态名确实压不进一行，正确做法是**缩短该语言的术语**（语言包层面），而不是放宽布局契约——因为布局契约一放宽就会影响全部 9 个状态、3 种语言。

---

## B12 Pagination

现状：前台 `.pagination` / 后台 `.page-number` 命名分叉。

```css
.ds-pagination { display: flex; align-items: center; gap: var(--ds-space-4);
  flex-wrap: wrap; min-width: 0; }
.ds-pagination__item {
  min-width: 36px; min-height: 36px; padding-inline: var(--ds-space-10);
  display: inline-grid; place-items: center;
  border: 1px solid var(--ds-color-border-subtle); border-radius: var(--ds-radius-lg);
  background: var(--ds-color-bg-surface); color: var(--ds-color-ink-secondary);
  font-size: var(--ds-text-sm); font-variant-numeric: tabular-nums; cursor: pointer;
  transition: border-color var(--ds-duration-fast), color var(--ds-duration-fast);
}
.ds-pagination__item:hover { border-color: var(--ds-color-border-strong); color: var(--ds-color-ink); }
.ds-pagination__item[aria-current="page"] {
  background: var(--ds-color-ink); color: var(--ds-color-ink-inverse);
  border-color: var(--ds-color-ink); font-weight: var(--ds-weight-semibold); }
.ds-pagination__item:disabled { opacity: var(--ds-btn-disabled-opacity); cursor: not-allowed; }
.ds-pagination__ellipsis { min-width: 24px; text-align: center; color: var(--ds-color-ink-tertiary); }
```

| 项 | 规则 |
|---|---|
| 总页数 ≤7 | 全列出 |
| 总页数 >7 | `1 … 5 6 [7] 8 9 … 42`（当前页两侧各留 1） |
| 移动端 | ≤640px 只留「上一页 / 页码下拉 / 下一页」 |
| 无障碍 | `nav[aria-label="分页"]` + `aria-current="page"` |

---

## B13 Navigation

### B13.1 前台顶栏

| 元素 | 规格 |
|---|---|
| 高度 | `--ds-header-h` 72px，sticky，`--ds-z-header` |
| 背景 | `--ds-color-bg-header` + `backdrop-filter: blur(12px)` |
| 品牌区 | `.brand` 字号 20px（原 21px）/ 字重 700 / 字距 `-0.04em` + `.brand-mark` 30×30 **`rotate(-4deg)` 禁改** |
| 主导航 | 间距 `--ds-space-28`（28px，与产品 `styles.css:93 .desktop-nav` 一致），字号 `--ds-text-md` 14px，选中态 = `ink` + 底部 2px `--ds-color-accent` 条 |
| 右侧动作 | `space-14` 间距，图标按钮 36×36 `radius-circle`（新规范；产品顶栏 `.theme-toggle` 现状仍 40×40，迁移差异见 AUDIT L-17） |
| 移动端 ≤820px | `.menu-toggle` 显示，导航进 `.mobile-nav`：`padding: 13px 12px` + 15px 字（行高 1.6 → 24px 文字盒）= **实测项高 50px**。此项**由 padding 驱动、无 `min-height`**（与桌面顶栏、后台侧栏项相反，须分开表述） |

> **`.brand-mark` 的 `rotate(-4deg)` 与三条横线几何是品牌资产，任何重构都不得改动**（K1）。可以改变它所在容器的尺寸，不可以改它自己。

> **已登记例外（移动端 `.mobile-nav a` 的 `13px` 内距）**：`13px` 不在 8/10/12/14 间距档内（A4.2）。这里**沿用产品现值**（`styles.css:115`），登记为 Phase ③ 待评估项：迁移时归入 `--ds-space-12` 或 `--ds-space-14`，会带来 ±1px 的项高变化（50 → 48 或 52），需签字确认后再改。不登记就等于留下一个"看起来合规但查不到出处"的数。

> **注意与 B-08 的联动（`15px → 14px`）**：AUDIT 的 B-08 已把 `15px → 14px` 登记为 P1 迁移项，作用对象**明确包含 `.mobile-nav a`**。一旦执行，文字盒变成 `14 × 1.6 = 22.4px`，该项高度会静默变为 `13 + 22.4 + 13 = `**`48.4px`**——同一个位置出现第三个错数。
> 因此 **Phase ③ 迁移 B-08 时，必须同时把该项改为显式高度**：`padding: 0 var(--ds-space-12)` + `min-height: 48px`，使高度不再随字号漂移；`48px` 与现状 50px 的 2px 差异须计入 AUDIT §L。
> **不写这一句，规范就在鼓励「高度随字号变」**——而 B13.2 侧栏项刚立的规矩是「高度由 `min-height` 决定」。两个导航位置用两套模型，读者只会抄错一个。

### B13.2 后台侧栏

| 项 | 规格 |
|---|---|
| 宽度 | 展开 248px / 收起 78px（`--ds-sidebar-w` / `-collapsed`） |
| 背景 | `--ds-color-bg-surface` + 右边框 `--ds-color-border-subtle` |
| 项高 | **42px** —— `min-height: var(--ds-nav-item-height)`（= 42px）+ `padding: var(--ds-nav-item-padding-y) var(--ds-space-12)`（= `0` × 12px）；圆角 `var(--ds-radius-md)`；字号 `var(--ds-text-md)`。**高度由 `min-height` 决定，垂直 padding 为 0** |
| 项字号 | `--ds-text-md` 14px，项内图标↔文字 `--ds-space-10` |
| 分组标题 | `--ds-text-2xs` 11px / `0.1em` 字距 / `--ds-color-ink-tertiary` / 全大写（落 `bg-surface` 底，4.69:1 ✅） |
| **激活态** | `bg: --ds-sidebar-active-bg`（pink）+ `ink: --ds-sidebar-active-ink` + 左侧 3px `--ds-color-accent` 竖条 + 字重 `--ds-weight-semibold`（**四者缺一即违规**，见 C3） |
| 收起态 | 只留图标，`justify-content: center`，`title` + `aria-label` 补全语义 |
| ≤820px | 变覆盖式抽屉：`translateX(-100%)` ↔ `0`，配 `.admin-overlay`（`--ds-z-scrim-local` 35） |

> 激活态用 pink 的规则见 **C3**（这不是漂移，是刻意的层级区分）。

**「演示即真相」硬规则（P1-3 定案：42px / 28px）**

导航高度曾有**四个**数字并存，而且**令牌自己也算不出任何一个**：

| 来源 | 项高 | 说明 |
|---|---|---|
| 产品实际 `admin.css:15 .nav-item` | **42px** | `min-height: 42px; padding: 0 12px` |
| 规范 B13.2（旧） | 44px | 写作「`space-14` × 2 + 文字」 |
| **令牌拼接结果（旧）** | **50.4px** | `space-14`×2 + 字盒 22.4px |
| 活文档演示（旧） | 40px | `padding: 8px 10px` |

**根因不是"谁抄错了"，是那句推导的算术前提错了**：「`space-14`×2 + 文字 = 44px」隐含假设文字盒 = 16px（即 line-height ≈ 1.14），而系统基准行高是 **1.6**（`styles.css:71 body`），14px 字的盒子是 **22.4px**。所以：

> ⚠ **`--ds-nav-item-padding-y: space-14` 这个值，在"想要 44"和"想要 42"两种目标下都算不出结果**——它拼出来是 50.4px。这不是三个数没对齐、挑一个就行，而是**其中一个值本身是错的**。因此**删除了该取值**，改为 `padding-y: 0` + `height: 42px`。

**最终定案**：项高 **42px**、主导航间距 **28px**、横向内距 **`space-12`（12px）**、垂直内距 **`0`**。

**为什么是 42 / 28：以产品为基准**（不是"以演示为准"）

| 依据 | 说明 |
|---|---|
| **K4 优先** | K4 要求产品**零改动**、渐进式接入。规范必须迁就现状，不能反过来要求产品改版——选 44 要动产品 2px，属 K1/K4 例外需签字 |
| **无障碍无冲突** | WCAG 2.5.8（AA）最小目标 **24px**，42 远高于门槛；44 只是 2.5.5 的 **AAA** 建议值，不是本期目标 |
| **可精确表达** | 42 由 `min-height` 精确承载；44 若靠 padding 表达需 11.5px/边，不落在 2px 刻度上，反而破坏 A4.1 的栅格纪律 |

> **关于「演示即真相」这条原则的边界**：它成立的前提是**演示已经对齐产品**。本轮不成立——演示当时是 40/24，比产品和规范都旧。所以正确的裁决顺序是：
> **产品现状（K4 硬约束）→ 规范 → 演示**。
> 演示只是真相的**候选**，产品才是最终裁决者。把「演示即真相」当成无条件规则，就会让一个过期的演示反向覆盖产品事实。

> **规则一（禁止反推）**：**不得用 `padding` + 文字盒推导组件高度**。要用高度就直接写 `min-height`，否则行高变化会静默改变控件尺寸。
> **规则二（三方一致）**：产品、规范、演示三者的数值必须相等，以 D4 的「声明级双向差集」为准。若不一致，按 **产品 → 规范 → 演示** 的顺序判定谁落后，不要各自维护两套。

### B13.3 语言切换 / 主题切换

| 控件 | 规则 |
|---|---|
| `.lang-switcher` | 触发按钮显示当前语言简称（中/日/EN），菜单用 `--ds-z-dropdown`；**不得显示 `中`/`日` 二字依赖 CSS `content`**（i18n 是文本节点扫描式，`content:` 不会被翻译） |
| 菜单项 | 项高 40px，`radius-md`，选中项 `bg-surface-selected` + `ink` |
| `.theme-toggle` | 40×40 圆形图标按钮，`aria-checked` 标记当前主题；图标切换沿用现有 sun/moon 逻辑 |
| 三语容错 | 语言菜单当前项文案「日本語（Japanese）」最长 → 菜单 `min-width: 148px`，不设 `max-width` |

---

## B14 Card

现状 6 种卡片形态（`.article-item` `.stat-card` `.ml-card` `.column-card` `.team-card` `.panel` `.side-card`）。归并为 **3 个基元 + 插槽**：

| 基元 | 结构 | 承接旧类 |
|---|---|---|
| **`.ds-card`** | head（可选）+ media（可选）+ body + foot（可选） | `.panel` `.side-card` `.stat-card` `.article-item` |
| **`.ds-card--media`** | media 置顶，图片 `aspect-ratio` + body | `.ml-card` `.column-card` `.hero-feature` `.carousel` |
| **`.ds-card--person`** | avatar + 姓名 + 角色，横向紧凑 | `.team-card` `.sitemap-link` |

```css
.ds-card {
  background: var(--ds-card-bg); border: 1px solid var(--ds-card-border);
  border-radius: var(--ds-card-radius); padding: var(--ds-card-padding);
  box-shadow: var(--ds-card-shadow);
  display: grid; gap: var(--ds-space-12); min-width: 0;
  transition: box-shadow var(--ds-duration-base) var(--ds-ease),
              transform var(--ds-duration-base) var(--ds-ease);
}
.ds-card--flat { box-shadow: var(--ds-card-shadow-flat); }
/* 卡片内距 --ds-card-padding = space-16（20→16 缩小）；图片溢出边距用同一令牌取负，
   二者必须同源，否则圆角嵌套关系（A5）会被破坏 */
/* 可交互卡片：只做位移，不改阴影 —— 一屏多卡时阴影跳变会让页面整体闪动 */
.ds-card--interactive:hover { transform: translateY(-2px); }
.ds-card__media { margin: calc(var(--ds-card-padding) * -1) calc(var(--ds-card-padding) * -1) 0;
  overflow: hidden; border-radius: var(--ds-radius-xl) var(--ds-radius-xl) 0 0; }
.ds-card__media img { width: 100%; aspect-ratio: 5 / 3; object-fit: cover; display: block; }
.ds-card__title { margin: 0; font-size: var(--ds-text-xl); line-height: var(--ds-leading-snug);
  min-width: 0; overflow-wrap: anywhere; }
.ds-card__meta { color: var(--ds-color-ink-tertiary); font-size: var(--ds-text-xs);
  display: flex; flex-wrap: wrap; gap: var(--ds-space-10); }
```

**使用边界**：卡片内**不再嵌套卡片**（会出现双层描边+双层阴影，视觉噪声）。需要分组时用 `bg-sunken` 区块 + 分隔线。

---

## B15 Empty State（3 套命名 → 1）

| 旧类名 | 新类名 |
|---|---|
| `.ml-empty` | `.ds-empty` |
| `.user-empty` | `.ds-empty` |
| `.rbac-empty` | `.ds-empty` |

```css
.ds-empty {
  display: grid; place-items: center; gap: var(--ds-space-12);
  padding: var(--ds-space-48) var(--ds-space-24);
  text-align: center; color: var(--ds-color-ink-tertiary);
}
/* 图标尺寸 = 24 + 8 = 32px：由令牌相加得出，不是新魔法数字 */
.ds-empty__icon { color: var(--ds-color-border-strong);
  width: calc(var(--ds-icon-lg) + var(--ds-space-8));
  height: calc(var(--ds-icon-lg) + var(--ds-space-8)); }
.ds-empty__title { color: var(--ds-color-ink); font-size: var(--ds-text-md);
  font-weight: var(--ds-weight-semibold); min-width: 0; }
.ds-empty__hint { font-size: var(--ds-text-sm); max-width: 42ch; min-width: 0;
  overflow-wrap: anywhere; }
.ds-empty__action { margin-top: var(--ds-space-8); }
```

| 场景 | 文案结构 |
|---|---|
| 首次为空 | 图标 + 「还没有文章」+ 「创建第一篇」按钮 |
| 筛选无结果 | 图标 + 「没有匹配「关键词」的内容」+ 「清除筛选」链接 |
| 权限不足 | 图标 + 「你没有查看此内容的权限」+ 「联系管理员」说明（**无操作按钮**） |

`max-width: 42ch` 而不是固定 px：`ch` 随字号变化，中/日/英的长度自动适配（K3）。

---

## B16 Dropdown / Menu

```css
.ds-menu {
  position: absolute; z-index: var(--ds-z-dropdown);
  min-width: 148px; max-width: min(360px, calc(100vw - 32px));
  padding: var(--ds-space-6);
  background: var(--ds-color-bg-raised);
  border: 1px solid var(--ds-color-border-subtle);
  border-radius: var(--ds-radius-lg);
  box-shadow: var(--ds-shadow-e4);
  display: grid; gap: var(--ds-space-2);
}
.ds-menu__item {
  display: flex; align-items: center; gap: var(--ds-space-8);
  min-height: 40px; padding: var(--ds-space-8) var(--ds-space-10);
  border: 0; border-radius: var(--ds-radius-sm); background: transparent;
  color: var(--ds-color-ink); font-size: var(--ds-text-md); text-align: left;
  cursor: pointer; min-width: 0; overflow-wrap: anywhere;
}
.ds-menu__item:hover { background: var(--ds-color-surface-hover); }
.ds-menu__item[data-danger="true"] { color: var(--ds-color-danger-ink); }
.ds-menu__sep { height: 1px; margin: var(--ds-space-4) 0; background: var(--ds-color-border-subtle); }
```

**规则**：菜单项文案不得单行截断（K3）。现有 `.lang-menu` / `.topbar-popover` 迁移到此基元（`z-index` 统一到 `--ds-z-dropdown` 50）。

#### 键盘契约（P1-4 新增 · 声明 `role` 即承诺以下全部行为）

| 键 | 行为 |
|---|---|
| 触发键 / `Enter` / `Space` / `ArrowDown` | 打开菜单，焦点移至**第一项** |
| `ArrowUp` | 打开菜单，焦点移至**最后一项** |
| `ArrowDown` / `ArrowUp` | 在项间循环移动（roving tabindex，其余项 `tabindex="-1"`） |
| `Home` / `End` | 首项 / 末项 |
| `Enter` / `Space` | 激活当前项并关闭菜单 |
| `Escape` | 关闭菜单，**焦点归还触发按钮**（不是回到 body） |
| `Tab` | 关闭菜单并把焦点交给下一个可聚焦元素 |
| 点击外部 | 关闭菜单 |

DOM 必须同时具备：触发器 `aria-haspopup="menu"` + `aria-expanded` + `aria-controls`；容器 `role="menu"`；项 `role="menuitem"`。

> ⚠ **硬规则：未实现完整键盘行为前，不得声明 `role="menu"/"menuitem"`。**「`Escape` 后焦点归还触发器」尤其容易漏——不归还时焦点掉回 `<body>`，键盘用户要从页面顶部重新 Tab 过来。
> **本期未接 JS 时**：去掉 `role="menu"/"menuitem"`，改成普通链接列表 + `aria-label`。

---

## B17 Breadcrumb（面包屑）

> **收录说明**：C2 已指明「文章页与所有编辑类视图需要面包屑」，但本条在 Phase 2 初次交付时遗漏。活文档 `design-system.html` 已由原型构建师按现有令牌推导实现（标注「按现有令牌推导」），本节以**实际实现为准**将其正式收编，并补齐实现缺失的状态与折叠规则。核对结论见本节末「七、实现核对」。

### 一、用途与使用边界

| 场景 | 用 / 不用 | 理由 |
|---|---|---|
| 文章页（前台） | ✅ 用 | 用户在「首页 → 栏目 → 作者 → 文章」的路径上需要知道自己在哪 |
| 后台所有编辑类视图 | ✅ 用 | 从列表进入编辑是一条深路径，面包屑是唯一的「回上一级」入口 |
| 后台 analytics / overview 等一级视图 | ❌ 不用 | 层级 = 1，面包屑会退化成只显示「概览」一个词，是纯噪声 |
| 栏目页 / 标签页 / 归档页 | ⚠️ 条件用 | 仅当层级 ≥3 时用（如「首页 / 栏目 / 内容运营」）。层级 =2 时用页面标题即可 |
| Modal 内部 | ❌ 不用 | Modal 已有标题 + 关闭按钮，再放面包屑会出现两个「返航」控件 |
| 表格行内 | ❌ 不用 | 行内空间会被 `overflow-wrap` 撑成两行，破坏行高节奏 |

**两条硬规则**

1. **层级 ≥3 才用**。层级 2（首页 / 当前页）的信息量等价于页面标题，重复表达会让页面多一行灰字。
2. **最多 5 级**。超过 5 级说明信息架构本身有问题（比如「文章 / 分类 / 子分类 / 系列 / 标签 / 文章」），应先收敛分类层级，而不是让面包屑变长。

### 二、结构解剖

```html
<nav class="ds-breadcrumb" aria-label="面包屑">
  <a href="/">首页</a>
  <span class="ds-breadcrumb__sep" aria-hidden="true">/</span>
  <a href="/column">栏目</a>
  <span class="ds-breadcrumb__sep" aria-hidden="true">/</span>
  <span aria-disabled="true">草稿箱</span>          <!-- 可选：不可进的层级 -->
  <span class="ds-breadcrumb__sep" aria-hidden="true">/</span>
  <span aria-current="page">如何整理一套内容规范</span>  <!-- 当前项：不是链接 -->
</nav>
```

| 部件 | 约定 |
|---|---|
| 容器 | 必须是 `<nav>` + `aria-label`（中文「面包屑」，后台可「面包屑（后台）」）。**不用 `<div>`**——它是导航地标，读屏用户靠它跳转 |
| 可点项 | `<a>`。**不用 `<button>`**——它是跳转不是动作，`<a>` 才能被「在新标签页打开」等浏览器能力接管 |
| 分隔符 | `<span aria-hidden="true">/</span>`。用**文本节点**而非 CSS `content`，与 i18n 的文本节点扫描机制一致（D5） |
| 当前项 | `<span aria-current="page">`，**不是 `<a>`**。不可点、不可聚焦——用户已经在这一页，再给一个指向自己的链接是无效操作 |
| 不可进层级 | `<span aria-disabled="true">`（见状态集「禁用」） |

**分隔符用 `/` 而不是 `›` 或 `»`**
`›`（U+203A）在 `--ds-text-xs` 12px 下笔画过细，且部分日文字体把 `›` 当全角字符渲染，左右会各多出 0.5em 空白，导致「栏目 › 内容运营」看起来比「栏目 / 内容运营」宽 30%。`/` 在中/日/英三套字形体系里宽度稳定（半角），是唯一不会引起间距漂移的选择。

**溢出折叠规则（分两层，不靠 CSS 猜结构）**

| 层级 | ≥640px | <640px |
|---|---|---|
| 3 级 | 全展开，单行 | 全展开，允许换行至 2 行 |
| 4–5 级 | 全展开，允许换行 | **降级为「上一级 / 当前项」两段式**：`‹ 内容运营 / 如何整理…` |

降级实现是**内容策略**而非 CSS 魔法：后台在渲染时按视口决定输出哪几个节点，CSS 只负责 `flex-wrap: wrap`。
**禁止**用 `:nth-child` 隐藏中间项——面包屑层级是动态的（栏目可增删），`:nth-child` 会在层级变化时隐藏错项；也**禁止**用 `text-overflow: ellipsis` 截断当前项（K3：关键文案不得单行截断），当前项用 `overflow-wrap: anywhere` 换行。

### 三、尺寸变体：仅 1 档（`--ds-text-xs` 12px）

| 档 | 字号 | 行高 | 用在 |
|---|---|---|---|
| **默认（唯一）** | `--ds-text-xs` **12px** | `--ds-leading-normal` 1.5 | 前台文章页、后台全部编辑视图 |

**为什么不做 sm / md 两档**

- 面包屑在全站**只出现在页头**，永远处于「次级导航」这一种信息环境，不需要密度变体。
- 后台的密度差异已由 13/14px 的正文档位承担，面包屑不参与密集数据的呈现。
- **无场景的变体就是未来的漂移入口**——这正是本项目要治的病（22 种圆角 / 21 种字号都是"万一要用"攒出来的）。
- 若未来出现「Modal 头的紧凑面包屑」，才新增 `--ds-text-2xs`（11px）档，届时它对应的是新的信息环境，而不是"更小更好看"。

**为什么是 12px 而不是相邻的 11px 或 14px**：11px 是角标档（数字/分组标签），用来承载「栏目名 / 文章标题」这类中文字符串会明显吃力；14px 与正文同级，面包屑就会和页面标题抢层级——它必须比正文更弱一档才叫"次级导航"。12px 是全站唯一"可读但明显次级"的中文字号档。

### 四、状态集

| 状态 | 视觉 | 语义要求 |
|---|---|---|
| **可点项 default** | `--ds-color-ink-secondary`（6.09:1） | `<a href>` |
| **可点项 hover** | `--ds-color-accent`（5.03:1），`--ds-duration-fast` | 颜色变化即可，不加下划线（下划线会让 5 个节点同时抖动） |
| **可点项 focus-visible** | `outline: 3px solid var(--ds-color-focus-ring); outline-offset: 2px` | **实现缺失，须补**（见七-②） |
| **可点项 active** | 同 hover，无额外位移 | 面包屑是水平密集排列，位移会撞到分隔符 |
| **当前项** | `--ds-color-ink`（13.77:1）+ `--ds-weight-semibold` | `aria-current="page"`，**且不是 `<a>`** |
| **禁用项** | `--ds-color-ink-disabled`（3.08:1）+ `cursor: not-allowed` | `aria-disabled="true"`，保留在 DOM 中（层级不能断） |
| **分隔符** | `--ds-color-ink-tertiary`（4.58:1），**不加 opacity** | `aria-hidden="true"` |

**当前项不靠颜色区分（关键）**
当前项同时具备三个非颜色信号：① 它是唯一**不是链接**的节点（无 `href`、不可聚焦）；② 有 `aria-current="page"`（读屏会读「当前页」）；③ 字重 700 与可点项的 400 形成重量差。三者在灰度打印和色盲条件下依然可辨——**颜色只是第四个冗余信号**。

**为什么当前项字重用 `--ds-weight-semibold`（700）而不是 `--ds-weight-medium`（550）**：A3.4 已明确 550 在 `Microsoft YaHei`（Windows，主力用户群）上**折叠为 400**。若用 550，Windows 用户的当前项与链接**字重完全相同**，就只剩颜色一个信号——恰好违反上一条规则。而同一个「当前项」语义在 B12 Pagination 用的是 `--ds-weight-semibold`，两处必须一致。

### 五、令牌组合（可直接粘贴）

```css
/* 容器：导航地标 + 可换行 + 不吃固定宽度 */
.ds-breadcrumb {
  display: flex;
  align-items: center;
  gap: var(--ds-space-6);
  flex-wrap: wrap;            /* K3：日/英膨胀时换行而非溢出 */
  font-size: var(--ds-text-xs);          /* 12px：唯一档位 */
  line-height: var(--ds-leading-normal); /* 1.5：换行后两行不粘连 */
  color: var(--ds-color-ink-tertiary);   /* 容器默认色 = 分隔符与禁用项兜底 */
  min-width: 0;                          /* K3 支柱：允许在 flex 父项里收缩 */
}

/* 可点项 */
.ds-breadcrumb a {
  color: var(--ds-color-ink-secondary);
  text-decoration: none;
  transition: color var(--ds-duration-fast) var(--ds-ease);
}
.ds-breadcrumb a:hover { color: var(--ds-color-accent); }
.ds-breadcrumb a:focus-visible {
  outline: var(--ds-focus-width) solid var(--ds-color-focus-ring);
  outline-offset: var(--ds-focus-offset);
  border-radius: var(--ds-radius-xs);    /* 让焦点环贴合文字，不出现尖角 */
}

/* 分隔符：装饰节点，全不透明；nowrap 防止换行时 / 落到行首 */
.ds-breadcrumb__sep {
  color: var(--ds-color-ink-tertiary);
  white-space: nowrap;                   /* 仅 1 字符宽，不影响布局（见六） */
  user-select: none;                     /* 复制路径时不会把 / 带进剪贴板 */
}

/* 当前项：不是链接，靠 3 个非颜色信号区分 */
.ds-breadcrumb [aria-current="page"] {
  color: var(--ds-color-ink);
  font-weight: var(--ds-weight-semibold); /* 700，不是 550（见四） */
  min-width: 0;
  overflow-wrap: anywhere;                /* 长日文标题换行，禁止 ellipsis */
}

/* 禁用项：用于「不可进入的层级」 */
.ds-breadcrumb [aria-disabled="true"] {
  color: var(--ds-color-ink-disabled);
  cursor: not-allowed;
  min-width: 0;
  overflow-wrap: anywhere;                /* 禁用项同样可能是长日文层级名 */
}
```

> ⚠ **复制配方时的陷阱**：活文档为了让焦点态 / hover 态静态可见，使用了 `.is-focus-demo` / `.is-hover-demo` 这类演示类（`:is(:focus-visible, .is-focus-demo)`）。**这些演示类是活文档独有的**，产品代码复制配方时**必须去掉 `.is-*-demo` 分支**，只保留真实伪类：
> ```css
> .ds-breadcrumb a:hover { color: var(--ds-color-accent); }
> .ds-breadcrumb a:focus-visible { /* 同上三条声明 */ }
> ```
> 若把演示类一起抄进 `styles.css` / `admin.css`，任何带该类的元素都会**永久显示焦点环**，这不是可访问性增强而是视觉故障。

**间距为什么是 `--ds-space-6` 而不是 `--ds-space-4` 或 `--ds-space-8`**
面包屑的最小单元是「一个汉字高度的字形 + 一个 `/`」。4px 时 `/` 会与两侧文字粘连（`/` 本身左右有 bearing，视觉间隙比数值更小）；8px 时间隙会大于分隔符自身的字宽，整行看起来像被切成碎片。6px 与「chip 内距、kbd 内距」同档（`--ds-space-6` 的语义就是"紧贴"），是全站处理"小字形 + 紧凑排列"的统一档位。

### 六、三语容错（K3）

| 风险 | 规则 |
|---|---|
| 日文标题膨胀 1.3–1.6× | 当前项 `overflow-wrap: anywhere` + 容器 `flex-wrap: wrap`。**禁止给容器或当前项设 `width` / `max-width`（px）** |
| 英文长单词（`documentation`） | `overflow-wrap: anywhere` 已覆盖；不要用 `word-break: break-all`（会在中文词中间断） |
| flex 父项压缩 | 容器必须有 `min-width: 0`；否则放进 `.admin-topbar` 这类 flex 容器会被撑破 |
| 换行后的对齐 | `align-items: center` + `line-height: 1.5`。换行后第二行与第一行左对齐（不是居中），因为 `flex-wrap` 默认 `justify-content: flex-start` |
| 分隔符位置 | 换行时 `/` 可能出现在行首 → 加 `white-space: nowrap` 于分隔符自身（宽度仅 1 字符，不影响布局） |
| 屏幕阅读器 | 分隔符 `aria-hidden="true"`，否则读屏会在每个节点间念出"斜杠" |

**禁止**：对面包屑任何节点使用 `white-space: nowrap`（分隔符除外）。日文「コンテンツマネジメント」有 12 个假名，nowrap 会直接横向溢出。

### 七、实现核对（对照 `design-system.css` / `design-system.html`）

收编时按实际实现逐条核对，共发现 4 处偏差；原型构建师已全部处理并回传**无头 Chrome 计算样式实测值**（非目视推断）。下表为复核后的最终状态：

| # | 核对项 | 首轮结论 | 复核状态 | 实测证据 |
|---|---|---|---|---|
| ① | 令牌使用 | ✅ 15 个引用全部命中既有语义令牌，无越权引用 | — | 全页 298 个 `--ds-*` 引用，**未定义 0 个**；`design-system.css` 内 **0 处 hex、0 处 rgba 字面量** |
| ② | `focus-visible` 状态 | ⚠️ 实现缺失（只有 `a:hover`） | ✅ **已补齐** | `outline: 3px solid rgb(185,71,64)`、`outline-offset: 2px` |
| ③ | 当前项字重 | ⚠️ 用了 `--ds-weight-medium`（550） | ✅ **已改为 700** | `fontWeight: "700"`；页面上也标注了「与 B12 Pagination 同语义同重量」 |
| ④ | 分隔符 `opacity: .7` | ⚠️ 建议删除 | ✅ **已删除** | `opacity: "1"`；深色下 sep `rgb(167,176,169)` 对 cur `rgb(243,244,239)`，两主题相对关系一致 |
| ⑤ | DOM 语义 | ✅ `<nav aria-label>` + `<a>` + `<span aria-current>` + `aria-hidden` 分隔符 | 保持 | — |
| ⑥ | 溢出折叠 | ⚠️ 只依赖 `flex-wrap`，4–5 级在 375px 会换到 3 行 | ⚠️ **本期不改**（规范已补策略，见二） | 零 JS 是既定架构，折叠属渲染逻辑 |
| ⑦ | 分隔符载体 | ✅ 文本节点 `/` 而非 CSS `content` | 保持 | 符合 D5 的 i18n 约束 |
| ⑧ | 容器 `line-height` | ⚠️ 首轮仅靠继承，换行后行距不可控 | ✅ **已补** `--ds-leading-normal` | 计算值 18px |
| ⑨ | 禁用态 | ⚠️ 首轮状态集缺此档 | ✅ **已补** `[aria-disabled="true"]` | `rgb(125,134,129)` = `ink-disabled` 浅色值 ✓ |
| ⑩ | 状态集完整度 | — | ✅ 由 2 个示例扩为 **6 格**（default / hover / focus-visible / current / disabled / 日文长标题不截断） | — |
| ⑪ | 可点项 `border-radius` | 规范配方只在 `:focus-visible` 上声明 | ✅ **接受实现微增**（`a` 本身也加 `--ds-radius-xs`） | 无背景色时 `border-radius` 对 `a` 是 no-op，仅为让 hover 命中区与焦点环形状一致，**不需回写配方** |

**收编结论**：B17 的规范配方（第五节）与活文档实现现已**声明级（属性 + 值）双向零差集**。第五节本轮补入了 `white-space: nowrap`（分隔符）与 `min-width: 0; overflow-wrap: anywhere`（禁用项）两条——此前只在第六节的文字表格里描述、配方代码块中缺失。

**比对口径（升级说明）**：初版只核了「8 个关键属性名是否两边都有」，这是**必要而非充分**条件——属性名相同但取错值（例如 `gap: --ds-space-4` 而非 `--ds-space-6`）会被它漏掉。故改用**声明级双向差集**：把配方与实现各自解析为「选择器 → 属性: 值 集合」，归一化 `:is(:hover, .is-hover-demo)` → `:hover`、`:is(:focus-visible, .is-focus-demo)` → `:focus-visible` 后做双向差集。

| 选择器 | 声明级比对结果 |
|---|---|
| `.ds-breadcrumb` | ✅ 完全一致（含 `line-height: --ds-leading-normal`） |
| `.ds-breadcrumb a` | ⚠️ 实现多 `border-radius: var(--ds-radius-xs)` —— 即上表 ⑪ 已批准的 no-op 微增 |
| `.ds-breadcrumb a:hover` | ✅ 完全一致 |
| `.ds-breadcrumb a:focus-visible` | ✅ 完全一致（含 `border-radius`，与配方逐字同） |
| `.ds-breadcrumb__sep` | ✅ 完全一致（含本轮补入的 `white-space`） |
| `.ds-breadcrumb [aria-current="page"]` | ✅ 完全一致（含 700 字重） |
| `.ds-breadcrumb [aria-disabled="true"]` | ✅ 完全一致（含本轮补入的 `overflow-wrap`） |

**7 对 7 选择器 / 6 对逐字一致 / 1 对为已批准差异**；令牌差集双向皆空（15 = 15）。

> 补充一条实现细节的口径统一：`min-width: 0` 与 `overflow-wrap: anywhere` **必须成对出现**。前者只让 flex 子项「可收缩」，真正让长假名断行的是后者。两者缺一都不成立——只写 `min-width: 0` 会把长日文压出容器，只写 `overflow-wrap` 则子项仍可能被 flex 撑开。

唯一保留的已知行为是 ⑥ 的窄屏换行，已登记在 C1 的响应式策略里。

### 八、令牌决策：**不新增面包屑专用令牌**

曾考虑新增 `--ds-color-breadcrumb-sep`（分隔符色）与 `--ds-breadcrumb-gap`。**结论：不新增，全部复用现有语义令牌。**

| 理由 | 说明 |
|---|---|
| 1. 分隔符是装饰，不承载语义 | 它有 `aria-hidden="true"`，读屏不读它。为一颗 1 字符的装饰字形新开一个语义色令牌，会让语义层失去「每个令牌对应一种信息角色」的约束 |
| 2. 不能用 `--ds-color-border-*` 替代 | 那组令牌的对比度是为 **1px 线条**调的（`border-strong` 1.56:1、`border-subtle` 1.21:1）。同一个值用在 12px 字形上会几乎看不见——字形需要的是文字级对比（≥3:1） |
| 3. `--ds-color-ink-tertiary` 正好是那一档 | 4.58:1（浅）/ 7.97:1（深）：可见、但明显弱于可点项的 `ink-secondary`（6.09:1）与当前项的 `ink`（13.77:1）。三级文字层级天生就是「导航层级」的正确映射 |
| 4. 组件差异应由语义层**组合**表达，而非新增令牌 | A1.1 明确：组件层只消费语义层。一旦为单个组件开色令牌，下一个组件会照着开，最后又回到「22 种圆角」的老路。面包屑与分页、Tabs 的差异是**排布与权重**的差异，不是**颜色**的差异 |

同理 `gap` 直接复用 `--ds-space-6`（其语义本就是「紧贴」档，与 chip / kbd 内距同源），不需要 `--ds-breadcrumb-gap`。

> 结论：`tokens.json` 与 `design-tokens.css` **无任何改动**。

---

## B18 本期不做（明确标注，不静默省略）

| 组件 | 决策 | 理由与下期条件 |
|---|---|---|
| **Drawer / Sheet**（M5） | **本期不做** | 场景明确但无落地页：后台移动端筛选面板、媒体详情侧滑。本期用 Modal（≤640px 全屏）临时承接，行为差异可接受。下期条件：出现「需要在看列表的同时操作详情」的真实需求。已预留 `--ds-z-scrim-local` / `--ds-z-sidebar` 层级位。 |
| 自建 Select 面板 | **不做** | 无障碍成本极高（`aria-activedescendant` / 键盘 / 移动端原生选择器），原生 `<select>` + `appearance: none` 已能覆盖需求。 |
| 日期选择器 | **不做** | 29 页里只有「定时发布」需要，用原生 `<input type="date">` + `color-scheme` 处理深浅色。 |
| 富文本编辑器 UI | **不做** | 现有 `.editor-tool` 是原型示意，真实编辑器接入时应由编辑器自带主题。 |

> **本节在活文档中的形态**：`design-system.html` 同步登记为「B18 · 本期不做」**纯决策表**（无 demo 块、无代码配方），与本节编号一一对应。这样规范与活文档的 B 段编号完全对齐，且评审时「这个组件为什么没有」有唯一可查的答案——**静默省略比明确不做更危险**。
> 若活文档只覆盖 B1–B17 而无 B18，编号会再次分叉（规范有 B18、页面无 B18），这正是本项目要消除的那类不一致。

---

# C · 前后台差异化使用场景

## C1 布局与信息密度

| 维度 | 前台（阅读优先） | 后台（操作优先） |
|---|---|---|
| 正文基准字号 | `--ds-text-lg` **16px** | `--ds-text-sm` **13px** |
| 行高 | `1.6`（长文）/ `1.5` | `1.5` |
| 卡片内距 | `space-24` / `space-28` | `space-16` / `space-20` |
| 区块间距 | `space-56` / `space-64` / `space-96` | `space-32` / `space-40` |
| 内容区左右内距 | `space-24`（容器居中，最大 1200） | `space-32`（满宽，无最大宽） |
| 单屏信息量 | 少而大 | 多而密 |
| 表格 | 不使用（用列表卡） | 主载体 |

## C2 导航形态

| 维度 | 前台 | 后台 |
|---|---|---|
| 主形态 | 顶部横条（sticky 72px） | 左侧竖栏（248 / 78px 折叠） |
| 折叠方式 | 移动端进 `.mobile-nav` 下拉列表 | 桌面端收窄到 78px 图标栏；≤820px 变覆盖抽屉 |
| 层级 | 一级 + 二级（下拉/分类 tab） | 三级（分组标题 → 视图 → tab） |
| 面包屑 | 文章页需要 | 所有编辑类视图需要 |
| 页脚 | 有（Sitemap 入口） | 无 |

## C3 强调色规则（Q1：后台 pink 是**刻意的辅助强调**，不是漂移）

**正式规则：**

| 场景 | 前台 | 后台 |
|---|---|---|
| **主操作按钮**（提交/保存/创建） | `--ds-color-accent`（陶土红） | `--ds-color-accent`（**同一色**） |
| **当前导航项** | `ink` 文字 + 2px accent 下划线 | `--ds-color-aux-pink` 底 + `pink-ink` 文字 + 左 3px accent 竖条 |
| **链接 / 可点文字** | `--ds-color-accent` | `--ds-color-accent`（**同一色**） |
| **焦点环** | `--ds-color-focus-ring` | 同 |
| **选中行** | — | `--ds-color-surface-selected`（中性） |
| **状态 Pill** | `--ds-color-success/warning/info/danger` | 同（**不得**用 pink） |

### pink 辅助强调色的使用边界（允许 / 禁止清单）

**允许（仅 3 处）**

1. **后台侧栏当前视图的项底**（`--ds-sidebar-active-bg`），且必须同时有
   `pink-ink` 文字 + 左侧 3px accent 竖条。**三者同时出现才算合规**。
2. **后台侧栏计数/分组徽标**（`.sidebar-badge`），即现有用法。
3. **`tag-coral` / `topic-coral` 内容分类标签**（此时 pink 是「分类色」，与强调无关）。

**禁止（5 条）**

1. ❌ 后台任何**主按钮**用 pink。主操作永远 accent——否则「点哪里能提交」在前后台不一致。
2. ❌ 后台**链接/可点文字**用 pink。链接色全站唯一 accent。
3. ❌ 后台**状态 Pill** 用 pink（状态用 A1.4 的语义四族）。
4. ❌ pink 用于**错误/警告**暗示（那是 danger / warning 的职责）。
5. ❌ 前台任何位置用 pink 作「当前项」标识（前台当前项用 `ink` + accent 下划线）。

**为什么保留而不是统一为 accent（决策理由）**

- **操作语义不同**：前台顶栏的「当前项」是**位置指示**（你在哪一页），后台侧栏的「当前项」是**工作上下文指示**（你在哪个工作区）。后台同时存在 11 个视图和大量页内主按钮，如果两者都用 accent，会出现「侧栏红块 + 按钮红块」在视觉上抢同一个位置——**用户的注意力被分散到「哪里是红色」而不是「下一步做什么」**。
- **pink 是低饱和辅色**，在侧栏 248px 的窄容器里做 40×42px 的块状底（42px = `--ds-nav-item-height`，与 B13.2 一致），比 accent 更安静，符合「精密而安静」。
- **代价可控**：它只出现在一个位置，且被「左 3px accent 竖条」统一回主色体系，形成「pink 底 + accent 竖条」的组合标识——这是**一套标识**，不是两套颜色。

## C4 表格与图表

| 项 | 规则 |
|---|---|
| 表格字号 | `--ds-text-sm` 13px（dense 12px，白名单见 B9） |
| 数字对齐 | `font-variant-numeric: tabular-nums` + 右对齐（金额、计数、日期） |
| 图表趋势色 | 上升 = `--ds-color-success`；下降 = `--ds-color-danger`；主序列 = `--ds-color-accent` |
| 图表网格线 | `--ds-color-border-subtle`，`stroke-width: 1` |
| 图表标签 | `--ds-text-2xs` 11px + `--ds-color-ink-tertiary` |
| 空图表 | 用 `.ds-empty`，不用「一条平线」冒充数据 |
| 深色 | 图表全部用 `currentColor` 或 CSS 变量传色，禁止在 SVG 里写 `fill="#..."`（现有 `.line-chart` 用 `fill: var(--muted)` 是正确做法，保持） |

## C5 字号使用差异（白名单式）

| 档 | 前台 | 后台 |
|---|---|---|
| 2xs 11px | 元信息、Tag | 角标、图表标签、分组标题、kbd |
| xs 12px | 元信息、Tag、eyebrow | 状态 Pill、表格辅助、字段提示 |
| sm 13px | small 按钮、chip | **正文基准**、表格、按钮 |
| md 14px | **控件/正文默认** | 大标题以外的一切（topbar、表单） |
| lg 16px | **阅读正文** | 页头 h1 |
| xl 20px | 卡片标题 | 统计卡数值 |
| 2xl 26px | 区块标题 | — |
| 3xl 34px | 页面标题 | — |

> **只有一处「允许降档」**：后台表格正文用 `sm` 13px 而前台同内容用 `md` 14px。理由：后台一屏需要放 10–20 行，13px + 1.5 行高是「可读且能扫」的平衡点。这不算两套体系，因为**同一个语义档位（body）在两个场景取了相邻两档**，且都由令牌命名。

## C6 断点策略

| 断点 | 前台 | 后台 |
|---|---|---|
| ≥1180 | 满宽，正文 + 296px 侧栏 | 侧栏 248 展开，全视图可见 |
| 1020–1179 | 正文 + 侧栏，间距收窄至 `space-40` | 侧栏可收起至 78；图表从 4 列降 2 列 |
| 820–1019 | 侧栏下移（`.article-toc-card` `order: 1`） | 侧栏仍展开，表格可横向滚 |
| 640–819 | 单列，导航进 `.mobile-nav` | 侧栏变覆盖式抽屉 + `.admin-overlay` |
| <640 | 单列，页边距 16px，字号靠流式下调 | 表格转卡片式（`data-label`），工具条纵向堆叠 |

---

# D · 落地协作

## D1 接入五步顺序（K4 渐进式）

| 步 | 动作 | 风险 | 验收 |
|---|---|---|---|
| ① | 新增 `design-tokens.css`，在 `<head>` 引入（顺序任选，见文件头说明）。**此时不改任何现有 CSS** | 零 | 页面视觉**除 1 处已登记差异外像素一致**：`--placeholder` 对比度 2.38→3.75:1（见 AUDIT L-02）。`--focus-ring` 已回滚为原 rgba，**无差异** |
| ② | 兼容层生效验证：注释掉 `styles.css` 的 `:root` 令牌段，页面应**除同一处已登记差异外**不变（证明别名映射正确） | 低 | 浅/深两主题截图比对 |
| ③ | **低风险替换**：删除 `admin.css` 的 16 处硬编码色 → 换成语义令牌（P0） | 低 | 后台 11 视图深色下无破相 |
| ④ | **组件层收敛**：按 B1→B2→B5→B9→B11 顺序替换（按钮→表单→Modal→表格→状态）。**每完成一个组件，同步更新 `AUDIT.md` 状态列** | 中 | 该组件的 6 状态逐个目视 |
| ⑤ | 清理：字号/圆角/阴影/间距/断点替换（P1→P2），删除兼容层中已无引用的别名 | 中 | grep 确认 0 处旧值残留 |

**禁止跳步**：③ 未完成前不要做 ④。因为 Modal / Table 的重构依赖「后台已有正确的背景与描边令牌」。

## D2 旧值 → 新令牌映射

完整逐条表在 **`AUDIT.md`**。本节只给索引：

| 类别 | 条目数 | AUDIT.md 章节 |
|---|---|---|
| 硬编码色（后台 16 处 + 前台 1 处） | 17 | A-01 ～ A-17（P0） |
| 字号 21 种 | 21 | B-01 ～ B-21（P1） |
| 圆角 22 种声明 | 17 组 | C-01 ～ C-17（P1） |
| 阴影 15 种 | 15 | D-01 ～ D-15（P1） |
| 间距 40 个值 | 40 | E-01 ～ E-40（P2，机械替换） |
| 断点 11 个 | 11 | F-01 ～ F-11（P2） |
| 图标描边 8 种 | 8 | G-01 ～ G-08（P2） |
| 组件命名分叉 | 9 组 | H-01 ～ H-09（P1） |
| 状态色语义冲突 | 9 类 | I-01 ～ I-09（P0） |

> ⚠ **编号引用规则（防再犯）**：本项目存在**两套 I 编号体系**，这是既有事实，不是笔误——
> ① `00-需求摘要.md` §5.2（Phase 1 冻结产物，**权威**）：`I6` 焦点环、`I7` 状态色语义冲突、`I8` 同一组件多套命名、`I9` 前后台强调色分裂、`I10` 间距非栅格；
> ② 早期任务派发单（未冻结）：顺序不同，`I7` 焦点环、`I8` 状态胶囊。
> 因此**引用时一律带议题名称，不写裸编号**。例：写「状态色语义冲突（需求摘要 I7）」而不是「I8」——后者在两套体系下指向两个不同议题，按编号交叉查找必然扑空。
> 本文档正文中的 `I-01`～`I-09` 是 `AUDIT.md` 的**细项编号**（第三套，按议题展开的逐条行号），与上述 `I1`～`I10` 是不同层级，不可混引。

## D3 禁改清单（K6 / K1）

| # | 禁改项 | 原因 |
|---|---|---|
| 1 | `.brand-mark` 的 30×30 尺寸、`rotate(-4deg)`、三条横线的 `width/height/translateY` | 品牌资产，改一个像素即失去识别 |
| 2 | `app.js` / `admin.js` 的任何交互逻辑 | 回归面失控 |
| 3 | `index.html` / `admin.html` 的 DOM 结构与 `data-page` / `data-view` 值 | 路由与视图切换依赖它 |
| 4 | `i18n.js` 的字典键（中文原文）与 `MutationObserver` 机制 | 改键即静默丢失翻译 |
| 5 | `localStorage` 键：`zhijian-theme` / `zhijian-lang` | 破坏主题与语言的持久化 |
| 6 | 令牌真源的双主题机制（`html[data-theme-resolved]`） | 改选择器 = 深色全站失效 |
| 7 | `--mark-bar` 的颜色 | 品牌 mark 的一部分 |
| 8 | 现有 `:focus-visible`、`.sr-only`、`.skip-link`、`prefers-reduced-motion` | 无障碍底线（K7） |

**允许但需评审**：`--accent` 的 21px→20px（`.brand` 字号）、`--radius` 16px 相关元素从 24/22 归并到 22、`font-weight` 650→700。这三项是**有意收敛**，登记在 AUDIT.md 的「视觉差异预期」列。

## D4 命名与评审约定

### 命名规范

| 层级 | 格式 | 例 |
|---|---|---|
| Primitive | `--ds-{色族}-{步值}` | `--ds-coral-600` |
| Semantic | `--ds-color-{类别}-{细节}` | `--ds-color-ink-secondary` |
| Component | `--ds-{组件}-{部件}-{属性}` | `--ds-btn-primary-bg` |
| CSS 类 | `.ds-{组件}` + BEM 式 `__`/`--` | `.ds-modal__panel` / `.ds-card--flat` |
| 状态属性 | `data-*` 而非新类名 | `data-status="published"` / `data-variant="primary"` |

**为什么状态用 `data-*`**：状态组合是乘法（3 变体 × 6 状态 × 2 尺寸 = 36 个类名）。用属性选择器可以把样式写成「变体一份 + 状态一份」，且与 JS 的 `aria-*` / `el.dataset` 天然对齐。

### 评审 checklist（每个 PR 逐项打勾）

- [ ] 新增颜色 0 处（`grep -nE '#[0-9a-fA-F]{3,8}|rgba?\(' 只看令牌文件以外是否命中）
- [ ] 新增 `z-index` 0 处，或已加入 A6.3 阶梯
- [ ] 新增字号 0 处，全部来自 8 档
- [ ] 新增圆角 0 处，全部来自 7 档
- [ ] 新增 `box-shadow` 0 处，全部来自 e0–e4 + accent
- [ ] 所有含文字的容器有 `min-width: 0` 或明确 `min-width`
- [ ] 所有新控件实现 hover / focus-visible / active / disabled 四态（有 loading 的实五态）
- [ ] 深色主题切换后无白底残影
- [ ] **新增/修改任何深色令牌时，`design-tokens.css` 4a（浅色）与 4b（深色）必须同改**，并在活文档深色模式下目视一次。4a/4b 是两段独立声明（CSS 无法复用同一份令牌），67 个语义令牌逐行重复——只改一处不会有任何报错，只会在黑底上露出白块。另：新增语义色时同步更新 `tokens.json` 与 `AUDIT.md`
- [ ] 日文模式下文案不溢出（用 `i18n` 切到 ja 实测，不是推断）
- [ ] 4 档断点各截图一张
- [ ] **从活文档复制的配方中不含 `.is-*-demo` 演示类**（`.is-focus-demo` / `.is-hover-demo` 等仅供活文档静态展示状态；抄进产品 CSS 会让元素永久显示焦点环或 hover 态）。检查方式：`grep -n 'is-focus-demo\|is-hover-demo\|is-active-demo' styles.css admin.css` 应为空
- [ ] **活文档的演示类必须带 `-demo` 后缀**（`is-focus-demo` / `is-hover-demo` / `is-active-demo`）。这是上一条 grep 能当守门员的前提：若写成 `is-active` 这类不带后缀的名字，grep 会漏。新增演示态时先定名，再加样式
- [ ] 新组件已在 `DESIGN-SYSTEM.md` B 段有配方，且已在 `design-system.html` 有对应演示（**规范与活文档双向无缺口**），且两侧已做**声明级（属性 + 值）双向差集**而非仅比对属性名
- [ ] 「必须成对出现」的约束已写清**各自的失效模式**，而不只是「两条都要加」。例：`min-width: 0` 缺了会被长日文压出容器、`overflow-wrap: anywhere` 缺了会被 flex 撑开；`flex-wrap: wrap` 与 `min-width: 0` 同理。只写数量的读者会记住"加两条"，重构时删掉一条而不自知——**写明失效方式，约束才会被正确维护**。**其中最隐蔽的一类是「其中一侧看起来完全正确」**：例如 B3 自定义控件的 `opacity: 0` + `1px` 视觉隐藏原生 input（标准做法，单看毫无破绽）必须与 `:focus-visible + .ds-check__box` 的焦点环配对——漏了焦点环，键盘用户完全看不到焦点、控件等于不可用；漏了视觉隐藏，原生控件与自绘方框重影。这类要按「**这一对是否完整**」而不是「这一条是否正确」来验，因为"对的那一半"不会引起任何怀疑，评审与自查都会下意识跳过它
- [ ] 删除或重命名令牌时，`design-tokens.css` 与 `tokens.json` 必须**双侧清零**。`tokens.json` 是机器可读副本、不是真源，但它对外承诺「与 CSS 同构」——**只删 CSS 会让那份承诺悄悄失效，且没有任何运行时报错**，下游会以为「名字还在，值总该还在」。本轮真实教训：`tokens.json` 因一次重命名遗留 **18 条失效引用**（键名改了、组件段的字符串引用没跟着改），全部靠人工比对才发现。检查方式：先 `grep -c '<令牌名>' design-tokens.css tokens.json`，两侧必须同时为 0 或同时 >0，不允许一侧 0 一侧 >0；重命名时还要跑 `tokens.json` 组件段的引用解析（见 AUDIT O.4 脚本）。
- [ ] 控件高度只允许由 `min-height` / `height` **显式给出**；**禁止用「上下内距 + 文字盒」反推高度**。文字盒 = 字号 × 行高，而行高会随字号迁移变化（如 B-08 的 `15px → 14px` 使字盒从 24 变 22.4），反推值必然漂移。**同一病根已在 B13 踩中两次**：`space-14×2 + 16` 得 44，令牌实拼 **50.4**；移动抽屉写 44，实际 **50.0**，B-08 执行后还会变成 **48.4**。第三次会以「48.4」的形式静默出现。判据：`grep` 组件规则里是否出现「padding + 行高/字盒」式的算术推导，或文档里是否出现「Npx × 2 + 文字 = Mpx」这类等式。

### 唯一允许的「令牌不可消费」例外

`@media` 断点必须写字面量（CSS 变量不能用于 media query）。`--ds-bp-*` 仅作为登记。评审时以「是否使用了 4 档之一」为准。

## D5 与 i18n / 主题机制的协作约束

### i18n（`i18n.js` 是文本节点扫描式，不是 data 属性驱动）

| 约束 | 原因 | 做法 |
|---|---|---|
| **CSS `content:` 不会被翻译** | i18n 只扫文本节点 | 组件内禁止用 `content:` 承载文案。现有 3 处（`""`、`"+"`、`"−"`）是纯符号，安全。新增符号须同样是**语言无关字符** |
| 新增组件文案必须用**中文原文**并登记进字典 | 键就是中文原文 | 例：`"批量删除"` 作为 key |
| 动态插入的 DOM 才需要关注 | `MutationObserver` 会处理，但有延迟 | 用 `data-i18n` 不生效，直接写中文文本节点 |
| 文案膨胀 1.3–1.6× | 日/英更长 | B.0 的 6 条基线 |
| 禁止对文案做 `text-transform: uppercase` 之外的变形 | 会破坏中文原文匹配 | `uppercase` 只用于 Latin-only 的 eyebrow |

### 主题（`zhijian-theme` → `data-theme-resolved`）

| 约束 | 做法 |
|---|---|
| 令牌只在 `html[data-theme-resolved]` 上切换 | 不要在组件里写 `html[data-theme-resolved="dark"] .my-comp {...}`（这是「组件自己处理深色」的反模式，会绕过令牌） |
| 组件只消费令牌 | 深色零成本 |
| 无 JS 时跟随系统 | `design-tokens.css` 4b 段 `@media (prefers-color-scheme: dark) html:not([data-theme-resolved])`（M12 已解决） |
| 原生控件深浅色 | `color-scheme: light \| dark` 写在 `:root` / 激活块上，radio / checkbox / file / 滚动条自动跟随（M7 的一半问题由此解决） |
| 新增的「装饰性」颜色 | 也必须双主题。如果某个效果只需要一种颜色（如品牌 mark 横条），用 `--ds-color-bg-mark-bar` 而不是裸色 |

---

## 附录 · 交付物清单

| 文件 | 作用 |
|---|---|
| `design-tokens.css` | 令牌真源（本文所有数值的唯一出处） |
| `DESIGN-SYSTEM.md` | 本文件：规则与决策理由 |
| `AUDIT.md` | 旧值 → 新令牌逐条映射 + 优先级 + 验证方法 |
| `tokens.json` | 机器可读副本，供 Figma 变量导入 |
| `design-system.html` | 活文档（Phase 3 产出，直接引用 `design-tokens.css`） |

## 附录 · 决策速查表（K8 一句话理由）

| 决策 | 取值 | 一句话理由 |
|---|---|---|
| 字号档数 | 8 | 21 种里只有 5 种出现 >30 次，其余是一次性值；8 档覆盖全部真实场景 |
| 字号步长 | 小 +1 / 大 +2+4+6+8 | UI 微调需整数线性，层级差需加速 |
| 最小字号 | 11px | 10px 在 macOS 上接近不可读；11px 是实测最大用户群 |
| 间距粒度 | 8–24 用 2px，其余 8px | 实测 616 条声明里峰值全在 8–24 且为偶数，改 4px 栅格要动 200+ 处 |
| 圆角档数 | 7 | 22 种声明里 5 个值占 80%；7 档能表达「控件的 10 / 卡片的 16 / 模态的 28」三层次 |
| 圆角步长 | +2+2+2+4+6+6 | 大容器需加速增长，否则显得尖 |
| 阴影级数 | 5（e0–e4） | 15 种声明里只有 e3 是主力（14 处）；补 3 级即可覆盖「微抬/轻浮/模态」 |
| z-index 档数 | 13 | 现有 10 个散值（2–100），补齐 toast/scrim/dropdown 三个语义位 |
| 断点 | 4 | 11 个里 4 个（420/460/520/600）不产生布局变化，只影响内距；720/760 与 820 差 60px |
| 动效档数 | 4 | 7 个值里 180ms 占 26 处；420ms 是唯一大位移，物理上无法压缩 |
| 图标描边 | 1.8 | 实测事实标准（×14），1.5 太虚 2.0 太糊 |
| 字重 | 4 | Windows 上 550–750 全折叠为 Bold，650 与 700 不可辨 |
| 状态色族 | 5（success/warning/danger/info/neutral） | 9 个状态类映射到 5 族，消除 3 处语义冲突 |
| 后台 pink | 保留（限 3 处） | 侧栏「工作上下文」与前台「页面位置」是不同语义，统一会让红块抢注意力 |
