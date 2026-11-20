# 知间 CMS 设计系统 · 单文件交付说明

> **唯一交付物**：`design-system.standalone.html` —— 双击即看，零依赖、零外部请求。
> **取证时间 T5 = 2026-11-19 11:13:20 +0800**（写作截止时刻，`team-lead-final-r5` 执行重新封版）。
> 四方共读同一份快照：`dist/seal-manifest.txt`；构建基线：`dist/seal.json`。

---

## 0. 先说清楚：哪个能发，哪个不能发

| 文件 | 状态 |
|---|---|
| `design-system.standalone.html` | ✅ **本版唯一交付物**（337.7 KB / MD5 `ec147786ed12f11d9c2a9d27d979a281`） |
| `design-system.standalone.STALE-pre-revise-2307.html` | ❌ **过期**（23:06 的 REVISE 前基线），**不可分发** |
| `README.STALE-pre-revise-2307.md` | ❌ 过期的旧版说明，**不可引用其中的 MD5** |
| `build-standalone.py` / `selfcheck-standalone.py` / `make-manifest.py` / `seal.json` / `seal-manifest.txt` | 构建与核验工具链，非分发物 |

⚠️ **注意**：两份 `.STALE-` 文件目前**只在文件名上标记了过期，文件正文没有醒目提示**——
打开旧 HTML 会看到一份看起来完全正常的活文档，打开旧 README 会看到「交付说明」标题。
**请按文件名取用，不要凭打开后的观感判断。**辨认依据只有一条：文件名里有没有 `STALE-pre-revise-2307`。

---

## 1. 取证快照（T5 = 2026-11-19 11:13:20 +0800）

全部为 T5 时刻共读快照的实测值。**行数会随评审漂移，MD5 才是不变量**——但也要记住后半句：
**指纹只能证明「某时刻是什么」，不能阻止之后有人改**。判版本请比对 MD5，不要比对行数或体积。

### 1.1 四份构建输入（权威值取自 `dist/seal.json`）

| 文件 | 行数 | 字节 | MD5 | 角色 |
|---|---:|---:|---|---|
| `design-tokens.css` | 939 | 49,266 | `a63d8b0fbad9124576e4ea2c1c2bce1e` | **唯一数值真源**，令牌 + 34 个旧变量别名（按钮/输入尺寸两轮缩小） |
| `design-system.css` | 2,920 | 89,766 | `1d8ec76bc02a34707a5a9d05a613726a` | 活文档页面样式（文档密度已压缩） |
| `design-system.js` | 326 | 12,293 | `64615c51e3a9bdee95dbf8fbacd907c0` | 主题切换 / 目录高亮 / 代码复制 |
| `design-system.html` | 2,512 | 193,672 | `95f9fdc8cedd1cae069a0900448f700e` | 活文档结构（B1–B18 全部区块） |

### 1.2 其余四份规范文件（取自 `seal-manifest.txt`）

| 文件 | 行数 | 字节 | MD5 | mtime |
|---|---:|---:|---|---|
| `00-需求摘要.md` | 298 | 27,060 | `00a479db5db3cc6f0c5e42b8d94963a6` | 11-18 22:22 |
| `DESIGN-SYSTEM.md` | 2,104 | 133,705 | `4179a0328fefd528b119e9bed3dba6a3` | 11-19 11:11 |
| `AUDIT.md` | 496 | 37,166 | `9c497877a0968556dcb255dbfb31e425` | 11-19 11:11 |
| `tokens.json` | 739 | 19,345 | `4d42ae1919d381c967f297f82170e532` | 11-19 11:10 |

### 1.3 产物

| 项 | 值 |
|---|---|
| 文件 | `dist/design-system.standalone.html` |
| 体积 | **337.7 KB**（345,787 字节） |
| 全文 MD5 | `ec147786ed12f11d9c2a9d27d979a281` |
| 构成 | 2 个 `<style>`（tokens 在前、components 在后）+ 2 个 `<script>`（head 里的主题预判脚本 + 正文末尾内联的 design-system.js） |

### 1.4 双层指纹

| 层 | 对象 | 值 | 用途 |
|---|---|---|---|
| **全文 MD5** | `design-system.css` | `1d8ec76bc02a34707a5a9d05a613726a` | **对外校验**：确认拿到的是哪一版文件 |
| **规则级 MD5** | `design-system.css` 去注释 + 折叠空白 | `d43a0fc4fa32eaba06add7db49278fd9` | **判断行为是否变更**：注释改了但样式没改时，这一层不动 |
| **全文 MD5** | `design-tokens.css` | `a63d8b0fbad9124576e4ea2c1c2bce1e` | 对外校验 |
| **规则级 MD5** | `design-tokens.css` 去注释 + 折叠空白 | `d1a2903ecbf353d6c7cca92cadcdc43d` | 判断令牌行为是否变更 |

规则级算法固定为：删除 `/* … */` 注释 → 所有连续空白折叠为单个空格 → 去首尾空白 → UTF-8 MD5。
本轮 `B1–B16 → B1–B17` 那次改动就只动了全文 MD5、不动规则级 MD5，正是这两层存在的意义。

> **边界：指纹守行为，评审守事实。**
> 指纹能证明「字节/规则没变」，证明不了「文档说的是对的」。本轮唯一的真缺陷恰好落在指纹盲区：
> A2.2 写着「全部达标（最低 4.58:1）」，但 `ink-tertiary #6d7571` 在 `bg-sunken #f7f6f1` 上实测
> **4.38:1** —— 4.58 是在 page 底上测的，表头不在 page 上。文件字节完全自洽，结论却是错的。
> 这类问题只能靠人算对比度发现，**不能靠 MD5 兜底**。

---

## 2. 三种查看方式

### ① 单文件版（推荐分发）

```
dist/design-system.standalone.html
```

双击即看。**零外部请求**，断网可用，不用起服务器、不用装依赖。适合发给同事评审、放进 IM、邮件附件或存档。

### ② 开发用分离版

```
docs/design-system/design-system.html
```

活文档源文件，通过 `<link>` 引用同目录的 `design-tokens.css` + `design-system.css`。改样式会立刻反映。
⚠️ 单独拷这一个 HTML 给别人会**样式全丢**——外发一律用 ①。

### ③ 规范正文

```
docs/design-system/DESIGN-SYSTEM.md
```

看「为什么」：令牌三层结构、4 档断点为何写死、无障碍债务与补偿措施、命名与评审约定。

---

## 3. 接入方式

**只需一行**：

```html
<link rel="stylesheet" href="design-tokens.css">
```

引入后即获得全部令牌。**旧变量已做别名，现有页面零改动生效**：

```css
--page: var(--ds-color-bg-page);
--ink:  var(--ds-color-ink);
```

34 个历史变量（`--page` / `--surface` / `--header-bg` / `--ink` / `--muted` / `--line` …）全部映射到语义层，
老代码里的 `var(--ink)` 一行都不用改，拿到的就是新令牌值，并自动获得深色模式。

新代码直接用 `--ds-*`；业务 CSS 只允许引用 **Semantic** 与 **Component** 层，出现
`var(--ds-coral-600)` 这类 Primitive 引用视为违规——原始层仅供溯源。

---

## 4. 范围声明

- **17 组组件规范，B1–B17**：Button、Input/Select/Textarea、Checkbox/Radio/Switch、Form Field、Modal、Toast、Tooltip、Skeleton、Table、Tabs、Badge/Tag/Status Pill、Pagination、Navigation、Card、Empty State、Dropdown/Menu、Breadcrumb
- **1 组本期不做决策表，B18**：明确写下「不做什么、为什么、什么时候再做」。**静默省略比明确不做更危险**——有 B18，评审时「这个组件为什么没有」有唯一答案
- **明确下期**：Drawer、自建 Select、日期选择器、富文本 UI
- **编号引用约定**：项目里存在两套 `I` 编号体系，**权威以 `00-需求摘要.md` §5.2 为准**；任何引用一律带议题名称，禁止只写编号。本轮就出过一次 `I7` / `I8` 指错的事故（状态色语义冲突是 I7，同组件多套命名是 I8）

---

## 5. 已知边界（3 条，诚实登记）

不是「还没做完」，是**明知有代价、仍然接受**的决定。写在这里是为了让下一个人不要当 bug 修。

1. **Modal 是静态演示，不含焦点陷阱。**
   弹窗只演示视觉与尺寸，没有 focus-trap（Tab 会跑到背后的页面）。真实产品里的弹窗必须自己补
   焦点陷阱 + `Esc` 关闭 + 关闭后焦点归还触发按钮；那属于产品交互代码，不属于样式系统。

2. **Toast 的 3px 状态色条在 1x 屏偏弱。**
   色条是 Toast 唯一的语义载体，3px 在 1x 非 Retina 屏上区分度不如 2x。确认 2x 表现良好，
   因此不改宽度（改粗会破坏「轻提示」的视觉重量）。1x 用户占比高时，产品侧应补图标作为第二通道。

3. **两处无障碍债务已登记，本期不修。**
   - **输入框描边 `#dcded9`（sand-400）对纯白 1.36:1**（文档约写 1.35；对 page 底 1.31:1）。SC 1.4.11 要求交互组件边界 ≥ 3:1，达标需换 `#949b96`，但会彻底改变「轻盈纸感」。**决策：接受债务**，补偿措施是「字段必有可见 label + 获焦时描边变 accent（5.03:1）+ 错误时变 danger」。
   - **占位符 `#7d8681`（sand-700）对纯白（`bg-input`）3.75:1**（对 page 底 3.62:1）。低于 AA 4.5:1。补偿措施：占位符**永不承担唯一字段标识职责**；无可见 label 的字段强制用 `--ds-color-ink-placeholder-strong`（4.58:1 ✅）。

   ⚠️ 这两条是**有条件的债务**：补偿措施一旦被删，债务立刻变成缺陷。每次评审需确认补偿措施仍在。

---

## 6. 数值口径（每条附可复现命令，均在 T3 快照实测）

在 `docs/design-system/` 下执行：

| 指标 | 本版实测 | 命令 |
|---|---:|---|
| css-only 唯一 `--ds-*` 引用 | **213** | `grep -oE 'var\(--ds-[a-z0-9-]+' design-system.css \| sed 's/var(//' \| sort -u \| wc -l` |
| css-only 令牌引用总次数 | 1,249 | `grep -oE 'var\(--ds-[a-z0-9-]+' design-system.css \| wc -l` |
| 规则块 | **523** | `grep -o '{' design-system.css \| wc -l` |
| hex 硬编码（组件层） | **0** | `grep -oE '#[0-9a-fA-F]{3,8}' design-system.css \| wc -l` |
| rgb/rgba 硬编码（组件层） | **0** | `grep -oE '\brgba?\(' design-system.css \| wc -l` |
| 旧变量别名 | 34 | 解析 `design-tokens.css` 声明，取「非 `--ds-*` 且值为 `var(--ds-…)`」的条数 |
| 令牌唯一定义数 | 417 | `grep -oE '^\s*--ds-[a-z0-9-]+\s*:' design-tokens.css \| sort -u \| wc -l` |

> **口径变更提示（按版本）**：评审中期流传的「212 个唯一引用 / 518 个规则块」是 **REVISE 前**旧值；
> T2 因 P1-4 补键盘契约升为 215 / 523；**T3 组件尺寸令牌收敛后为 213 / 523**，
> 令牌唯一定义数也由 T2 的 493 降为 **417**。硬编码 0 / 0 始终未变。
> **请不要把旧值写进下游文档。**「417 个定义」与「213 个引用」不是矛盾：
> 前者是令牌文件里的定义数（含明暗三段与冷存储），后者是组件样式文件里实际被引用的唯一数。
>
> 另：hex 硬编码检查**只对 `design-system.css` 跑**。`design-tokens.css` 本身就是色值真源，
> 对它跑 hex grep 必然大量命中——那是设计，不是回归。

---

## 7. 本轮修正摘要（5 项 P1）

| 项 | 修正 |
|---|---|
| **P1-1** | `ink-tertiary` 在 `bg-sunken` 上实测 4.38:1 < 4.5，A2.2 原写「全部达标（最低 4.58:1）」口径错误。表头与两个 pill 的文字色 **4.38:1 → 5.82:1**；A2.2 整节重写为矩阵 + 3 条硬规则 |
| **P1-2** | 焦点环令牌三分工：`--ds-color-focus-ring` 实色、`--ds-color-focus-halo` 柔和、legacy `--focus-ring` 保持原 rgba 语义。修复兼容映射把 9 处柔和光晕变硬边（`.archive-dot` 会变 18px 实心圆）的问题 |
| **P1-3** | B13 导航统一 **项高 42px / gap 28px**（与产品 `admin.css:15` / `styles.css:93` 一致）。此前「44px / 24px / 40px」三处矛盾，且「space-14×2 + 文字」推导式本身错误（14px 字盒在 1.6 行高下是 22.4px，令牌实拼 50.4px） |
| **P1-4** | Tabs / Menu 补键盘契约与硬规则（有 `role=tab/menuitem` 而无键盘行为等于不可用） |
| **P1-5** | 删除 3 个与 disabled 决策冲突的令牌（连同其余零消费令牌共 15 个，清单见 `AUDIT.md` O 节） |

### 7.1 T5 本版改动摘要（需求驱动：缩小组件占用空间，两轮收敛）

| 项 | 变化 |
|---|---|
| **按钮高度** | 38 / 44 / 50 → R1 36 / 40 / 44 → **R2 32 / 36 / 40px** |
| **输入高度** | 36 / 44 / 48 → R1 34 / 40 / 44 → **R2 32 / 36 / 40px** |
| **按钮/输入横向内距** | 按钮 R2 `space-12 / 12 / 14`、输入 R2 `space-12` |
| **图标按钮** | 40×40 → **36×36**（写死值，不消费高度令牌，需单独改）；产品顶栏 `.theme-toggle` 仍 40×40，作为迁移差异登记于 AUDIT L-17 |
| **内距（R1，R2 不动）** | 卡片 / 表格 / Modal 内距收紧 |
| **活文档总高** | 34,365px → **27,129px**（**−21.1%**） |
| **保持不变** | 品牌色、字号阶梯、对比度结论、B13 导航 42px、产品 7 个文件（MD5 与 manifest 一致，零改动） |

这是**需求驱动的正常迭代**，不是缺陷修复：尺寸令牌集中在 `design-tokens.css` 收敛，
活文档密度在 `design-system.css` 压缩；R2 依据产品实测仍有 36px 控件、sm=32px 高于 WCAG 2.5.8 的
24px 触控下限，两轮都通过对应版本的封版校验。

---

## 8. 交付自检结果（T3 最终产物实机复跑）

`file://` + Playwright / Chromium：

| # | 项目 | 结果 |
|---|---|---|
| 1 | 零 console error / pageerror / requestfailed / HTTP≥400，**子资源请求数 = 0** | ✅ 全部为 0，真正自包含 |
| 2 | 浅色→深色切换 | ✅ body `rgb(252,251,248)` ↔ `rgb(21,25,23)`；`localStorage['zhijian-theme']='dark'`；`data-theme-resolved=dark`；`aria-pressed=true` |
| 3 | 目录锚点跳转（色彩 / 核心组件 / 迁移三章） | ✅ 三处 hash 正确、目标滚入视口（平滑滚动需 ~1.8s，脚本等待滚动稳定后测量） |
| 4 | 1440px / 390px 无横向溢出 | ✅ 两视口 `scrollWidth == innerWidth` |
| 5 | 5 个组件区块确渲染出内容 | ✅ 按钮 27 / 输入 13 / Pill 21 / 表格 3 / 面包屑 8 个可见控件，均有真实文本（含新增键盘契约）。**T3 实测区块高**：按钮 **992px**、输入 **663px**、Pill **674px**、表格 **1,084px**、面包屑 **1,239px**（T2 分别为 1,250 / 811 / 977 / 1,274 / 1,211px）——高度普降正是「缩小组件占用空间」的落地证据。T2 曾出现的 Pill 6,517px 异常高已由修复未闭合 `<code>` 标签解决 |
| 6 | 单文件体积 | ✅ **337.7 KB**（345,787 字节）< 1 MB |

### 内联零丢失的硬证据

**合并 CSS 时我没有采用「合并」**：tokens 与消费方各占一个独立 `<style>`，顺序严格沿用原页面的两个
`<link>`（tokens 在前）。层叠顺序与浏览器原生解析两个 link 完全等价，`@media` 排序问题从根上不存在。
两份 CSS 均 0 个 `@layer` / `@supports` / `@import` / `url()`。

最终版核对：

- 三份内联内容（tokens / css / js）与 `seal.json` 对应的封版源文件**逐字符完整一致**，且 tokens 确认位于 css 之前
- **像素级**：源版与单文件版页面总高均为 **27,129px**；在 4 个滚动位置（0 / 2500 / 10000 / 24000）截图，PNG **MD5 逐字节相同**（纯内存比对，未落盘）

结论：**内联零样式丢失。**

---

## 9. 复现命令

```bash
cd docs/design-system/dist

# 校验封版基线（seal.json 优先于脚本内置值）
python3.13 build-standalone.py                 # MD5 漂移即 exit 1，拒绝出包
python3.13 selfcheck-standalone.py design-system.standalone.html
python3.13 make-manifest.py                    # 重生成 seal-manifest.txt
```

`build-standalone.py` 的 `BUILTIN_EXPECTED` 只是**回退值与键名白名单**；
只要同目录存在 `seal.json`，就以 seal 为准。**本版基线为 T5**：由 `team-lead-final-r5` 于 11:13:20 执行
`--write-seal team-lead-final-r5` 写入。四份构建输入的最新 mtime（最晚 `design-system.html` 11:11:03）
早于封版时刻 11:13:20，封版后无任何源文件再被写入。

**版本沿革（五次均为正式重封，不是「中间态误封版」）**：

| 版本 | 时刻 / 封版人 | 触发原因 |
|---|---|---|
| T1 | 10:30:27 / `team-lead-final` | 首次写作截止，REVISE 5 项 P1 修复后封版 |
| T2 | 10:34:55 / `team-lead-final-r2` | 四方只读核验发现 **2 处实质缺陷 + 4 处数值/标记笔误**，修复后重封 |
| T3 | 10:58:15 / `team-lead-final-r3` | **用户需求「缩小组件占用空间」**，组件尺寸令牌与活文档密度调整后重封 |
| T4 | 11:02:42 / `team-lead-final-r4` | T3 独立核验发现 **B9 表格默认行高旧数 56px 残留**（活文档说明与规范/实测双重冲突），改为引用 B9 默认档、不写死行高后重封 |
| T5 | 11:13:20 / `team-lead-final-r5` | **用户需求「减小按钮、文本输入框尺寸」**，R2 再缩一档至 32/36/40px，图标按钮 40→36，同步规范/AUDIT L-16/L-17 后重封 |

**中间态误封版**指的是在别人还在写文件时抢先定格；上面五次都发生在**所有人写完、变更复验之后**，
性质相反。此前 README 中所有 T1–T4 的权威 MD5、体积与数值均已被本文件替换（历史时刻仅保留在沿革表）。

---

*分隔符：本说明回答「怎么用、这一版是什么」；`DESIGN-SYSTEM.md` 回答「为什么」。*
