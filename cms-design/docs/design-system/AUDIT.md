# 知间 CMS 设计系统审计与迁移映射 AUDIT.md

| 项 | 内容 |
|---|---|
| 版本 | 1.0.0 |
| 目标读者 | 执行替换的前端开发 |
| 上游 | `00-需求摘要.md`（Phase 1）· `DESIGN-SYSTEM.md`（规则依据） |
| 数值真源 | `design-tokens.css` |
| 用法 | 按优先级批次执行；每完成一行，把「状态」改为 ✅ 并填日期 |

---

## 0 · 优先级定义与验证方法编号

### 优先级

| 级别 | 范围 | 为什么这个顺序 |
|---|---|---|
| **P0** | 硬编码色 17 处、状态色语义冲突 9 类、禁用态与焦点环 | 这几项**在深色主题下会直接破相 / 无障碍不达标**，且改动量小。先做能立刻降低风险 |
| **P1** | 字号、圆角、阴影、组件命名分叉 | 视觉一致性主体，改动量大但可分批。必须在 P0 之后，因为它们依赖正确的背景与描边令牌 |
| **P2** | 间距、断点、图标描边与尺寸 | 机械替换量最大（600+ 条），收益是「节奏」而非「修错」。放最后，且允许分文件逐步推进 |

### 验证方法编号

| 编号 | 方法 | 具体操作 |
|---|---|---|
| **V1** | 零命中检查 | `grep -nE '#[0-9a-fA-F]{3,8}\|rgba?\(' <改动文件>`，期望只命中令牌文件 |
| **V2** | 双主题截图 | 同一视图各截浅色 / 深色一张，逐像素比对（或目视确认无白底残影、无描边消失） |
| **V3** | 三语实测 | 切到 日本語、English，确认无溢出、无截断、无挤压。**必须实测，不许推断** |
| **V4** | 四断点回归 | 1440 / 1180 / 820 / 640 / 375 五个宽度各看一次 |
| **V5** | 对比度计算 | 用 WCAG 公式算新组合；本文件已给出预期值，实测偏差 >0.1 视为异常 |
| **V6** | 键盘走查 | 只用 Tab / Shift+Tab / Enter / Esc 完成该组件的全部操作，确认焦点环可见 |
| **V7** | 活文档比对 | 与 `design-system.html`（Phase 3）同组件逐状态比对 |
| **V8** | 计算样式断言 | DevTools 或 `getComputedStyle` 确认 `background-color` 解析出的是预期 hex，而非 `var(...)` 未解析 |

---

# A · 硬编码色（P0）

> 背景：`styles.css` 令牌段之外仅 1 处硬编码，说明令牌化路径已验证可行；`admin.css` 有 **16 处硬编码 + 0 个令牌定义**，是漂移主源。

| # | 位置 | 旧值 | 新令牌 | 视觉差异 | 验证 |
|---|---|---|---|---|---|
| A-01 | `admin.css:69` `.topbar-popover` box-shadow | `0 18px 48px rgba(0,0,0,0.18)` | `var(--ds-shadow-e4)` | 略大略柔（38→60 模糊），深色下由纯黑转为 0.48 纯黑 | V2 |
| A-02 | `admin.css:247` `.filter-chip.is-active span` bg | `rgba(255,255,255,0.5)` | `var(--ds-alpha-white-50)` | 无（等值） | V8 |
| A-03 | `admin.css:291` `.mp-backdrop` bg | `rgba(0,0,0,0.5)` | `var(--ds-color-overlay)` | 浅色下由纯黑转为暖近黑（更不「脏」）；深色下 0.5→0.62（更深） | V2 |
| A-04 | `admin.css:292` `.mp-dialog` box-shadow | `0 24px 70px rgba(0,0,0,0.28)` | `var(--ds-shadow-e4)` | 70→60 模糊，0.28→0.14 不透明度：更轻、更「纸感」 | V2 |
| A-05 | `admin.css:340` `.ml-view-btn.is-active` box-shadow | `0 1px 3px rgba(0,0,0,0.1)` | `var(--ds-shadow-e1)` | 3→2 模糊，几乎不可辨 | V2 |
| A-06 | `admin.css:359` `.ml-tone-green` bg | `rgba(36,92,70,0.12)` | `var(--ds-color-aux-mint)` | **可见**：12% 绿雾 → `#dff1e8` 实色底。这是修正（coral/blue/amber 三色都用实色 soft token，green 是唯一的例外） | V2 + V7 |
| A-07 | `admin.css:373` `.ml-card:hover` box-shadow | `0 6px 18px rgba(0,0,0,0.08)` | `var(--ds-shadow-e2)` | 18→16 模糊，轻微 | V2 |
| A-08 | `admin.css:380` `.ml-type-badge` box-shadow | `0 1px 4px rgba(0,0,0,0.12)` | `var(--ds-shadow-e1)` | 4→2 模糊，更锐 | V2 |
| A-09 | `admin.css:512` `.admin-overlay` bg | `rgba(0,0,0,0.4)` | `var(--ds-color-overlay-soft)` | 浅色下转暖近黑；色值等亮度 | V2 |
| A-10 | `admin.css:712` `.status-switch::after` bg | `#fff` | `var(--ds-color-bg-raised)` | 浅色 = 纯白（无差）；**深色下 #fff → #262c28**（原来是深色主题里的一块死白） | V2 |
| A-11 | `admin.css:712` `.status-switch::after` shadow | `0 1px 3px rgba(0,0,0,0.25)` | `var(--ds-shadow-e1)` | 轻微 | V2 |
| A-12 | `admin.css:767` `.rbac-switch::after` bg | `#fff` | `var(--ds-color-bg-raised)` | 同 A-10 | V2 |
| A-13 | `admin.css:767` `.rbac-switch::after` shadow | `0 1px 3px rgba(0,0,0,0.25)` | `var(--ds-shadow-e1)` | 轻微 | V2 |
| A-14 | `admin.css:782` `.um-backdrop` bg | `rgba(0,0,0,0.5)` | `var(--ds-color-overlay)` | 同 A-03 | V2 |
| A-15 | `admin.css:784` `.um-dialog` box-shadow | `0 24px 70px rgba(0,0,0,0.28)` | `var(--ds-shadow-e4)` | 同 A-04 | V2 |
| A-16 | `admin.css:802` `.button-danger` color | `#fff` | `var(--ds-color-on-danger-solid)` | 浅色 = 白（无差）；**深色下白 → `#2a1512`**，修复深色下白字压在浅红底上的低对比 | V2 + V5 |
| A-17 | `styles.css:678` `.lang-menu` box-shadow | `0 16px 40px rgba(0,0,0,0.16)` | `var(--ds-shadow-e4)` | 略大略柔 | V2 |

**批次验收**：`grep -nE '#[0-9a-fA-F]{3,8}|rgba?\(' admin.css` 应只剩 0 条（`rgba` 全部来自 `var()` 展开，不再有字面量）。`styles.css` 同样为 0。

> **注意**：`--thumb-border: rgba(41,43,42,.05)` 在令牌文件中定义为 `--ds-alpha-ink-05`，属于合法的「值层」alpha，不算硬编码。`box-shadow` 内部 rgba 同理，但必须来自 `--ds-shadow-*`。

---

# B · 字号：21 种 → 8 档（P1）

**执行方式**：全局搜索 `font-size:`，按此表替换。建议用编辑器的「替换全部 + 逐条确认」，因为同一个 px 值在不同语义位置可能映射不同档（见备注）。

| # | 旧值 | 次数 | 新令牌 | px | 备注 / 例外 |
|---|---|---|---|---|---|
| B-01 | `10px` | 5 | `var(--ds-text-2xs)` | 11 | 角标（`.sidebar-badge` `.role-builtin` `.ml-type-badge` `.filter-chip span` 计数） |
| B-02 | `10.5px` | 2 | `var(--ds-text-2xs)` | 11 | `.ml-card-body > small` `.ml-card-meta` |
| B-03 | `11px` | 38 | `var(--ds-text-2xs)` | 11 | 原样，仅换令牌名 |
| B-04 | `12px` | 61 | `var(--ds-text-xs)` | 12 | 原样 |
| B-05 | `12.5px` | 3 | `var(--ds-text-xs)` | 12 | 半像素在非 Retina 屏渲染不稳定 |
| B-06 | `13px` | 78 | `var(--ds-text-sm)` | 13 | 原样（**最大用户群**） |
| B-07 | `14px` | 49 | `var(--ds-text-md)` | 14 | 原样 |
| B-08 | `15px` | 14 | `var(--ds-text-md)` | 14 | `.desktop-nav a` `.mobile-nav a` `.notice` 等；导航取 14 更紧凑。**联动（见 `DESIGN-SYSTEM.md` B13）**：`.mobile-nav a` 沿用产品现值 `padding: 13px`（已登记例外），本条执行后字盒由 `15×1.6=24px` 变 `14×1.6=22.4px`，项高静默从 `50px` 变为 **`48.4px`**（13+22.4+13）。这与规范原写的 44、令牌拼接的 50.4 构成同一位置的三个数，迁移时须一并确认，不得各自为政 |
| B-09 | `16px` | 11 | `var(--ds-text-lg)` | 16 | 原样 |
| B-10 | `17px` | 9 | `var(--ds-text-lg)` | 16 | `.hero-summary` 等导语，并入阅读基准 |
| B-11 | `18px` | 7 | `var(--ds-text-xl)` | 20 | `.topic span` `.hero-metrics strong`。**若该处是长文本则改用 `lg` 16px** |
| B-12 | `19px` | 3 | `var(--ds-text-xl)` | 20 | 图标按钮内字号 / `.hero-metrics strong` |
| B-13 | `20px` | 10 | `var(--ds-text-xl)` | 20 | 原样 |
| B-14 | `21px` | 2 | `var(--ds-text-xl)` | 20 | `.brand` 21→20。**已登记为预期视觉差异**（D3 允许项） |
| B-15 | `22px` | 4 | `var(--ds-text-xl)` | 20 | — |
| B-16 | `24px` | 4 | `var(--ds-text-2xl)` | 26 | `.hero-feature-body h2` 等卡片大标题 |
| B-17 | `26px` | 3 | `var(--ds-text-2xl)` | 26 | 原样 |
| B-18 | `27px` | 1 | `var(--ds-text-fluid-3)` | — | 轮播标题的 clamp 上限，整条替换为流式令牌 |
| B-19 | `28px` | 3 | `var(--ds-text-2xl)` | 26 | `.section-head h2` |
| B-20 | `30px` | 3 | `var(--ds-text-fluid-2)` | — | 页面标题，整条替换为流式令牌 |
| B-21 | `32px` | 1 | `var(--ds-text-fluid-1)` | — | 同上 |

**流式标题（10 处 `clamp()`）统一替换**

| 旧 clamp | 位置 | 新令牌 |
|---|---|---|
| `clamp(36px, 4.2vw, 56px)` | `.hero-copy h1` | `var(--ds-text-fluid-hero)`（下限 34，与 3xl 对齐） |
| `clamp(21px, 2.2vw, 27px)` | `.carousel-caption h3` | `var(--ds-text-fluid-3)` |
| `clamp(30px, 3.4vw, 42px)` `clamp(30px, 4vw, 44px)` `clamp(32px, 3.6vw, 46px)` `clamp(32px, 4vw, 44px)` `clamp(32px, 4vw, 50px)` `clamp(34px, 4vw, 52px)` `clamp(35px, 8vw, 48px)` | 各页面 h1 | `var(--ds-text-fluid-1)`（`clamp(30px, 4vw, 44px)`） |
| `clamp(26px, 3vw, 34px)` | `admin.css` 页头 | `var(--ds-text-fluid-2)` |
| `clamp(72px, 13vw, 128px)` | 404 巨型数字 | **保留为特例**，但改用 `calc()`：`calc(var(--ds-text-3xl) * 3.2)`，见下 |

> 404 的 `clamp(72px, 13vw, 128px)` 是**图形而非标题**（视觉上是插画），不纳入字号阶梯，但也不允许裸写。建议：
> ```css
> .error-zero { font-size: clamp(calc(var(--ds-text-3xl) * 2.1), 13vw, calc(var(--ds-text-3xl) * 3.8)); }
> ```
> 这样它仍然随基准字号缩放，而不是一个孤立的 72/128。

**批次验收**：`grep -oE 'font-size: *[0-9.]+px' *.css | sort -u` 结果应为空（全部为 `var(--ds-text-*)`）。V3 + V4。

---

# C · 圆角：22 种声明 → 7 档 + pill + circle（P1）

| # | 旧值 | 次数 | 新令牌 | 值 |
|---|---|---|---|---|
| C-01 | `4px` `5px` | 6 | `var(--ds-radius-xs)` | 6px |
| C-02 | `6px` | 9 | `var(--ds-radius-xs)` | 6px |
| C-03 | `7px` | 2 | `var(--ds-radius-xs)` | 6px |
| C-04 | `8px` | 11 | `var(--ds-radius-sm)` | 8px |
| C-05 | `9px` | 14 | `var(--ds-radius-sm)` | 8px |
| C-06 | `10px` | 21 | `var(--ds-radius-md)` | 10px |
| C-07 | `11px` | 6 | `var(--ds-radius-md)` | 10px |
| C-08 | `12px` | 16 | `var(--ds-radius-lg)` | 12px |
| C-09 | `14px` | 6 | `var(--ds-radius-lg)` | 12px |
| C-10 | `15px` | 2 | `var(--ds-radius-xl)` | 16px |
| C-11 | `16px` | 5（令牌 `--radius`） | `var(--ds-radius-xl)` | 16px |
| C-12 | `18px` | 10 | `var(--ds-radius-2xl)` | 22px |
| C-13 | `20px` | 3 | `var(--ds-radius-2xl)` | 22px |
| C-14 | `22px` | 4 | `var(--ds-radius-2xl)` | 22px |
| C-15 | `24px` | 4 | `var(--ds-radius-2xl)` | 22px |
| C-16 | `26px` `28px` | 3 | `var(--ds-radius-3xl)` | 28px |
| C-17 | `999px` | 21 | `var(--ds-radius-pill)` | 999px |
| C-18 | `50%` | 25 | `var(--ds-radius-circle)` | 50% |

**已知视觉差异**：C-12/C-13/C-15（18/20/24 → 22）会让 `topic` 卡、`carousel`、`hero-feature` 的圆角统一到 22px。这是本次收敛中**唯一可见的圆角变化**，属于预期。C-05（9→8）与 C-09（14→12）在 40px 级元素上肉眼几乎不可辨。

**验证**：V2 + V7。`grep -oE 'border-radius: *[0-9]+px' *.css | sort -u` 应为空。

---

# D · 阴影：15 种 → e0–e4 + accent（P1）

| # | 旧值 / 位置 | 次数 | 新令牌 |
|---|---|---|---|
| D-01 | `var(--shadow)` = `0 14px 38px rgba(41,43,42,.07)` | 14 | `var(--ds-shadow-e3)`（**等值**） |
| D-02 | `var(--shadow-accent)` = `0 8px 18px rgba(185,71,64,.18)` | 1 | `var(--ds-shadow-accent)`（**等值**） |
| D-03 | `0 18px 48px rgba(0,0,0,.18)` | 1 | `var(--ds-shadow-e4)` = A-01 |
| D-04 | `0 24px 70px rgba(0,0,0,.28)` | 2 | `var(--ds-shadow-e4)` = A-04 / A-15 |
| D-05 | `0 16px 40px rgba(0,0,0,.16)` | 1 | `var(--ds-shadow-e4)` = A-17 |
| D-06 | `0 6px 18px rgba(0,0,0,.08)` | 1 | `var(--ds-shadow-e2)` = A-07 |
| D-07 | `0 1px 3px rgba(0,0,0,.25)` | 2 | `var(--ds-shadow-e1)` = A-11 / A-13 |
| D-08 | `0 1px 3px rgba(0,0,0,.1)` | 1 | `var(--ds-shadow-e1)` = A-05 |
| D-09 | `0 1px 4px rgba(0,0,0,.12)` | 1 | `var(--ds-shadow-e1)` = A-08 |
| D-10 | `inset 0 0 0 2px var(--surface)`（`.tone-picker` 选中环） | 1 | 保留（是描边不是阴影），但要换成 `box-shadow: 0 0 0 2px var(--ds-color-bg-raised) inset` |
| D-11 | `none` / 无阴影声明 | 多处 | `var(--ds-shadow-e0)`（不需要写，删除即可） |
| D-12 | **新增能力**：`e1` 微抬升 | — | `var(--ds-shadow-e1)`：供 chip / 行内卡片 hover 使用 |
| D-13 | **新增能力**：`e2` 轻浮 | — | `var(--ds-shadow-e2)`：供下拉菜单内层、Tooltip |
| D-14 | **新增能力**：深色镜像 | — | 全部 e1–e4 在深色下自动切换为 `rgba(0,0,0,.32–.48)` |
| D-15 | `.ds-skeleton::after` 的渐变 | — | 非阴影，用 `--ds-color-skeleton-shine` |

**批次验收**：`grep -nE 'box-shadow:[^;]*rgba' *.css` 应只剩 0 条字面量。V2（深色下阴影必须变深，不能消失）。

---

# E · 间距：51 个实测值 → 20 档（P2）

**执行方式**：这是最大的一批（600+ 条声明）。建议按「文件 × 语义区块」分批，每批跑一次 V4。

| 旧值（次数） | 新令牌 | 旧值（次数） | 新令牌 |
|---|---|---|---|
| `1px`(3) `3px`(15) | `--ds-space-4` | `22px`(16) | `--ds-space-24` |
| `2px`(31) | `--ds-space-2` | `24px`(33) | `--ds-space-24` |
| `4px`(28) | `--ds-space-4` | `25px`(1) `26px`(10) | `--ds-space-28` |
| `5px`(15) `6px`(33) `7px`(14) | `--ds-space-6` | `28px`(17) | `--ds-space-28` |
| `8px`(79) `9px`(24) | `--ds-space-8` | `30px`(7) `32px`(9) | `--ds-space-32` |
| `10px`(84) `11px`(28) | `--ds-space-10` | `34px`(6) `36px`(9) `38px`(5) | `--ds-space-40`（区块）／`--ds-space-32`（控件） |
| `12px`(84) `13px`(13) | `--ds-space-12` | `40px`(6) `42px`(1) | `--ds-space-40` |
| `14px`(74) `15px`(4) | `--ds-space-14` | `46px`(2) `48px`(3) `52px`(3) | `--ds-space-48` |
| `16px`(70) `17px`(2) | `--ds-space-16` | `54px`(1) `56px`(5) `58px`(1) | `--ds-space-56` |
| `18px`(53) | `--ds-space-18` | `60px`(3) `62px`(1) `64px`(4) `66px`(2) | `--ds-space-64` |
| `20px`(35) | `--ds-space-20` | `72px`(1) `78px`(1) `80px`(2) `84px`(1) | `--ds-space-80` |
| — | — | `90px`(1) `92px`(1) `96px`(1) | `--ds-space-96` |

**三条替换规则（避免机械替换出错）**

1. **奇数 → 就近偶数半档**：`9→8`、`11→10或12`、`13→12`、`15→14或16`、`17→16或18`。判据是「这一侧需要更紧还是更松」：控件内距取紧（向下），区块间距取松（向上）。
2. **30–40 区间 → 32 或 40**：控件用 32，区块用 40。
3. **超过 40 的值 → 严格 8 倍数**：48 / 56 / 64 / 80 / 96。

**负值不纳入阶梯**（共 3 处，` -1px / -8px / -14px`）：它们是 `.is-collapsed` 侧栏激活条的偏移量，属于几何计算而非间距，保留原值但加注释说明。

**批次验收**：V4（间距改动最易引发溢出，必须每个断点看一次）→ V3（日文换行行为随内距变化）。`grep -oE '(padding|margin|gap)[a-z-]*: *[0-9]+px' *.css` 应只剩 0 条。

---

# F · 断点：11 个 → 4 档（P2）

| # | 旧断点 | 归属 | 新断点 | 说明 |
|---|---|---|---|---|
| F-01 | `420px` | 前台 | → **640px** | 只影响内距与字号，640 一档 + 流式字号可覆盖 |
| F-02 | `460px` | 前台 | → **640px** | 同上 |
| F-03 | `520px` | 后台 | → **640px** | 同上 |
| F-04 | `600px` | 前台 | → **640px** | 同上 |
| F-05 | `640px` | 前台 | **保留** | `--ds-bp-sm` |
| F-06 | `720px` | 前台 | → **820px** | 与 760 只差 40px，不构成独立布局变化 |
| F-07 | `760px` | 后台 | → **820px** | 同上 |
| F-08 | `820px` | 前台 + 后台 | **保留** | `--ds-bp-md`（唯一的重叠断点，现在成为统一断点） |
| F-09 | `980px` | 后台 | → **1020px** | 图表降列的阈值，1020 更接近真实内容宽度 |
| F-10 | `1020px` | 后台 | **保留** | `--ds-bp-lg` |
| F-11 | `1180px` | 前台 | **保留** | `--ds-bp-xl` |

**合并时的注意事项**

- 420/460 两条原本控制「按钮全宽」「字号下调」，合并到 640 后这些规则在 460–640 区间会**提前生效**。执行前需确认：该区间的视觉是否可接受（V4 的 640 档必看）。
- 820 是唯一前后台共用的断点，合并后前后台在此处的行为统一，是收益最大的一条。

**验证**：`grep -oE 'max-width: *[0-9]+px' *.css | sort -u` 输出必须只有 `640px / 820px / 1020px / 1180px` 四行。V4。

---

# G · 图标：描边 8 种 + 尺寸 4 种（P2）

| # | 旧描边 | 次数 | 新值 |
|---|---|---|---|
| G-01 | `1` | 1 | `var(--ds-icon-stroke)` 1.8 |
| G-02 | `1.5` | 3 | `var(--ds-icon-stroke)` 1.8 |
| G-03 | `1.6` | 4 | `var(--ds-icon-stroke)` 1.8 |
| G-04 | `1.7` | 2 | `var(--ds-icon-stroke)` 1.8（`.icon-btn svg`） |
| G-05 | `1.8` | **14** | `var(--ds-icon-stroke)` 1.8（**事实标准**） |
| G-06 | `1.9` | 1 | `var(--ds-icon-stroke)` 1.8 |
| G-07 | `2` | 5 | `var(--ds-icon-stroke)` 1.8（`.carousel-arrow svg` 等） |
| G-08 | `2.5` | 2 | `var(--ds-icon-stroke)` 1.8 |

| 旧尺寸 | 新令牌 |
|---|---|
| `17px` | `var(--ds-icon-xs)` 16px |
| `18px` / `19px` | `var(--ds-icon-sm)` 18px |
| `20px` | `var(--ds-icon-md)` 20px |

**统一基线**（每处 svg 必须具备）：

```css
fill: none;
stroke: currentColor;
stroke-width: var(--ds-icon-stroke);
stroke-linecap: round;
stroke-linejoin: round;
```

**例外**：≤14px 的极小图标可用 `var(--ds-icon-stroke-thin)` 1.5（描边在极小尺寸下会视觉加粗），全站预计 ≤2 处，须在代码注释标注原因。

**验证**：`grep -oE 'stroke-width: *[0-9.]+' *.css | sort -u` → 只剩 `var(--ds-icon-stroke)` 与 `var(--ds-icon-stroke-thin)`。V7（把不同处图标并排看，重量是否一致）。

---

# H · 组件命名分叉（P1）

| # | 现状 | 新基元 | 迁移方式 | 验证 |
|---|---|---|---|---|
| H-01 | Modal 遮罩 3 套：`.admin-overlay` / `.mp-backdrop` / `.um-backdrop` | `.ds-modal__scrim` | `.admin-overlay` **不迁**（它是局部遮罩，见 H-02）；`mp` / `um` 两套合并为 `.ds-modal` | V6（焦点陷阱 / Esc / 滚动锁） |
| H-02 | `.admin-overlay` 被误当 Modal 遮罩 | `--ds-z-scrim-local`（35）+ 保留类名 | 明确语义：它是「后台移动侧栏的局部遮挡」，**不是对话框遮罩**，不参与 Modal 统一 | V4（820 断点抽屉行为） |
| H-03 | 对话框 2 套：`.um-dialog` / `.mp-dialog` | `.ds-modal__panel` | 尺寸档 sm/md/lg 对应 420/560/760 | V7 |
| H-04 | 分页 2 套：`.pagination`（前台）/ `.page-number`（后台） | `.ds-pagination__item` | 统一 36×36 + `radius-lg` | V2 + V3 |
| H-05 | 空态 3 套：`.ml-empty` / `.user-empty` / `.rbac-empty` | `.ds-empty` | 图标 + 标题 + hint + 可选操作 | V3（hint `max-width: 42ch`） |
| H-06 | 字段提示 3 套：`.field-hint` / `.field-note` / 无 | `.ds-field__hint` / `.ds-field__error` | hint 与 error 互斥 | V7 |
| H-07 | Switch 2 套：`.status-switch` / `.rbac-switch` | `.ds-switch`（Checkbox 基元的 `role="switch"` 变体） | 视觉合并，`aria-checked` 保留 | V6 |
| H-08 | 计数徽标 7 套：`.nav-count` `.count-pill` `.sidebar-badge` `.admin-tag` `.role-badge` `.ml-type-badge` `.tab-count` | `.ds-badge` | 按语义分 Badge / Tag / Pill 三类（见 DESIGN-SYSTEM B11） | V7 |
| H-09 | Tab 3 套：`.category-tab` / `.account-tab` / `.admin-tab` | `.ds-tab`（`data-variant="underline\|pill"`） | 前台 underline，后台 pill | V3（日文标签多时横向滚动而非挤压） |

---

# I · 状态色语义冲突（P0）

| # | 类名 | 语义 | 旧配色 | 新配色 | 冲突原因 | 验证 |
|---|---|---|---|---|---|---|
| I-01 | `.status-published` | 已发布 | `mint` / `mint-ink` | `success-surface` / `success-ink` | 与分类色混用 | V5（7.21:1）|
| I-02 | `.status-approved` | 已通过 | `mint` / `mint-ink` | 同上 | 同上 | V5 |
| I-03 | `.status-active` | 启用 | `mint` / `mint-ink` | 同上 | 同上 | V5 |
| I-04 | `.status-pending` | 待审 | `blue-soft` / `blue-ink` | `warning-surface` / `warning-ink` | **与 reviewing 同色** | V5（7.15:1）|
| I-05 | `.status-reviewing` | 审核中 | `blue-soft` / `blue-ink` | `info-surface` / `info-ink` | 同上 | V5（6.15:1）|
| I-06 | `.status-rejected` | 已拒绝 | `pink-soft` / `pink-ink` | `danger-surface` / `danger-ink` | **与 spam 同色，且未用 danger** | V5（5.89:1）|
| I-07 | `.status-spam` | 垃圾 | `pink-soft` / `pink-ink` | `danger-solid` / `on-danger-solid`（实心） | 实心形式与 rejected 区分「终态 vs 可挽回」 | V5（5.55:1）|
| I-08 | `.status-draft` | 草稿 | `apricot` / `apricot-ink` | `bg-sunken` / `ink-tertiary` | apricot 现在是 warning 的 surface，再兼职就重演 M8 | V5（4.58:1）|
| I-09 | `.status-inactive` | 停用 | `page` / `muted` | `transparent` + `inset border` + `ink-tertiary` | 边界不可见 | V2（深色下描边须可见） |

**验证关键**：把 9 个 pill 并排放在深色与浅色下，检查**任意两个相邻状态是否可区分**。V7 必做。

---

# J · 缺失项补齐（M1–M12）

| # | 缺失项 | 补齐方式 | 优先级 | 验证 |
|---|---|---|---|---|
| M1 | **禁用态体系**（`:disabled` 仅 7 处 / 1414 行） | 令牌 `--ds-btn-disabled-opacity` / `--ds-color-surface-disabled` / `--ds-color-ink-disabled` / `--ds-color-border-disabled`；规范 B1/B2 给出四态写法 | **P0** | V6：键盘 Tab 到禁用元素应跳过；鼠标 hover 应显示 `not-allowed` |
| M2 | **加载 / 骨架 / 进度**（0 处） | 新增 `.ds-skeleton`（B8）+ `<progress>` + `accent-color` + 按钮 loading 态 | P1 | 弱网模拟（DevTools Slow 3G）下观察 |
| M3 | **统一 Modal 基元** | `.ds-modal`（B5），含焦点陷阱 / Esc / 滚动锁 / 焦点归还 | **P0** | V6 全套 |
| M4 | **Tooltip**（0 处） | 新增 `.ds-tooltip`（B7） | P1 | V3（260px 上限内日文换行） |
| M5 | **Drawer / Sheet** | **本期不做**（B18 已标注） | — | — |
| M6 | **后台 Toast** | `.ds-toast` 前后台共用（B6） | P1 | V2（深色下 ink/inverse 反转正确） |
| M7 | **原生控件裸奔** | `.ds-check`（B3）覆盖 checkbox/radio/switch/file；`color-scheme` 让未覆盖的原生控件自动深色化 | **P0** | V6 + V2 |
| M8 | **success / warning 语义色** | A1.3 四族表（success/warning/danger/info） | **P0** | V5 全部达标 |
| M9 | **z-index 阶梯** | A6.3 十三档 | P1 | `grep -oE 'z-index: *[0-9]+' *.css` 应只剩 `var(--ds-z-*)` |
| M10 | **组件文档** | 本套 5 件套 + `design-system.html` 活文档 | P1 | — |
| M11 | **栅格列定义** | A4.4：`--ds-shell/gutter/grid-*` + `.ds-grid-12` | P2 | V4 |
| M12 | **`prefers-color-scheme` 兜底** | `design-tokens.css` 4b 段 | **P0** | 禁用 JS（DevTools 关闭 JS）后系统切深色，页面应变深色 |

---

# K · 焦点环与交互态（P0）

| # | 现状 | 处理 | 优先级 | 验证 |
|---|---|---|---|---|
| K-01 | 焦点环宽度 3px（4 处）与 4px（1 处）并存。**其中 `styles.css:475 .archive-dot` 的 4px 不是焦点环，是装饰性光晕**（10px 圆点 + 4px 光环 = 14px 视觉直径） | 真正的焦点环统一 `--ds-focus-width: 3px`；`.archive-dot` **改归「装饰性光晕」并豁免统一化**（它不是焦点指示器，不适用 SC 1.4.11） | P1 | V6 + V2（光晕视觉直径仍为 14px） |
| K-02 | 焦点环偏移 3px | 统一 `--ds-focus-offset: 2px`（实色环用 2px 更贴合） | P1 | V6 |
| K-03 | 全库排查「非焦点态误用环形令牌」共 2 处：`admin.css:305 .mp-card.is-selected` 用 `--pink-soft` 作**选中态环**（不是焦点环，原判需更正）；`admin.css:413 .upload-dropzone` 用 `--pink-soft` 作 hover/focus **背景**。`--focus-ring` 本身**只有 `.archive-dot` 一处非焦点用途** | 选中态环改 `--ds-color-accent-subtle`（与 C3 的 pink 语义务约区分开）；dropzone 底改 `--ds-color-accent-subtle`；`.archive-dot` 保留但标注为光晕 | **P0** | V6 + V5 |
| K-04 | 焦点指示器 `rgba(185,71,64,.32)` 对白底仅 ~1.9:1，不满足 SC 1.4.11 的 3:1。**但直接改实色会让 10 处 legacy 焦点指示器与 1 处装饰光晕同时变硬**（P1-2） | **双轨 + 明确时点**：`--ds-color-focus-ring`（实色 5.03:1）供**新组件**（Phase ① 起立即生效）；兼容层 `--focus-ring` **回到旧 rgba 原值**，**Phase ① 不修（保 K4 像素一致）**，**Phase ③ 随样式迁移改实色**。legacy 的 10 处按 N-06 登记 | **Phase ① 不修 / Phase ③ 改实色** | V5（新组件）+ V2（Phase ① legacy 外观不变） |
| K-05 | `:hover` 73 处 vs `:focus-visible` 5 处 | 每个交互元素必须 hover 与 focus-visible 成对出现 | **P0** | V6：只按 Tab 能否走完全部操作 |
| K-06 | `:active` 覆盖不全 | 按钮 / 可点卡片补 `translateY(0) scale(0.985)` | P1 | — |
| K-07 | 输入框 focus 只用 outline | 改用「描边变红 + 3px 光晕」双信号（B2） | P1 | V2 |

---

# L · 视觉差异预期汇总（评审时须逐条确认并签字）

> 以下变化是**有意为之**，不是回归。评审若不接受，需要回到 `DESIGN-SYSTEM.md` 修改对应决策，而不是在代码里打补丁。
>
> **条目口径**：本节共 **11 条主项**（L-01 ～ L-11）+ **2 条子项**（L-01a / L-01b，是 L-01 因 P1-2 双轨方案拆出的两个方向，**不额外计数**）。表格行数为 14 是因为 L-01a/L-01b 各占一行且 L-13 为后续追加——**实际差异数是 11 + 1（L-13）= 12 条**，其中 L-01a 为**零差异**（回滚），因此「会产生可见变化」的是 **11 条**。

| # | 差异 | 幅度 | 位置 | 理由 |
|---|---|---|---|---|
| L-01a | **legacy `--focus-ring` 保持 `rgba(.,.32/.4)` 原值不变** | **零** | 现有 10 处焦点指示器 + `.archive-dot` 光晕 | 保 K4「零视觉变化」，指纹可验 |
| L-01b | **新组件**焦点环用 `--ds-color-focus-ring` 实色（5.03/7.77:1） | 新组件才有 | 新组件配方 | 无障碍达标（SC 1.4.11）；与 legacy 并存不冲突 |
| L-02 | 占位符 由 `#a2aaa6` 变 `#7d8681` | 可见 | 全站输入框 | 对比 2.38→3.75（A2.5 例外条款） |
| L-03 | `.brand` 字号 21→20px | 极小 | 前后台品牌区 | 并入 8 档阶梯 |
| L-04 | 圆角 18/20/24 → 22px | 可见 | `.topic` `.carousel` `.hero-feature` `.mp-card` | 圆角阶梯收敛 |
| L-05 | 圆角 9→8、14→12px | 极小 | 多处控件 | 同上 |
| L-06 | `.ml-tone-green` 由 12% 绿雾变实色底 | 明显 | 媒体库 | 与另三色 tonal 一致性 |
| L-07 | `pending` 由蓝变琥珀、`draft` 由琥珀变灰、`rejected/spam` 由粉变红 | **明显** | 后台 6 个视图 | 状态语义正式化（I 节） |
| L-08 | 字体栈插入日文字族 | 无（中文）/ 修复（日文） | 全站 | K3 |
| L-09 | 字重 650/750 → 700 | 极小 | 多处强调字 | Windows 不可辨，规范简化 |
| L-10 | `.status-switch` 圆点深色下由白变深灰 | 明显（仅深色） | 后台表格 | 修死白 |
| L-11 | 遮罩由纯黑变暖近黑 | 可见 | 全部浮层 | A1.3 |
| L-12 | section 间距 56→56（不变）/ 78→80 / 92→96 | 极小 | 前台首页 | 严格 8 倍数 |
| L-13 | 表头文字 / 中性 pill 文字 由 `ink-tertiary` 改 `ink-secondary` | 可见（略深） | 后台全部表格、draft/inactive pill | `ink-tertiary` 在 `bg-sunken` 底仅 4.38:1 不达 AA（A2.2） |
| L-14 | **组件规格缩小（两轮完整沿革）**<br>按钮 `38/44/50` → R1 `36/40/44` → **R2 `32/36/40px`**<br>输入 `36/44/48` → R1 `34/40/44` → **R2 `32/36/40px`**<br>按钮横向内距 `space-14/18/24` → R1 `14/14/18` → **R2 `12/12/14`**<br>输入横向内距 `space-14` → **R2 `space-12`**<br>卡片内距 `20→16`、Modal `24→20`、表格纵向 `12→8`（R1，R2 不动） | **可见（全站控件持续变紧）** | 前台 + 后台全部按钮/表单/卡片/表格 | 两轮都回归产品实测：R1 依据 `.admin-search` 40 / `.review-btn` 36 / `.page-number` 36；**R2 依据仍有 36px 控件，故 md=36 取实测值**，sm=32 仍高于 WCAG 2.5.8 的 24px 触控下限。原 44/50 是规范收敛值而非产品现状，缩小是消除新的不一致；基础层 `space-*` 与全部色彩令牌两轮均未改 |
| L-15 | 侧栏激活块文案 `40×44px` → `40×42px` | 文字修正 | C3 | 原值违反 K1 中的 `--ds-nav-item-height: 42px`，属既有笔误，本轮顺带对齐（非视觉变化） |
| L-16 | 图标按钮变体 `40×40 → 36×36`（`.ds-btn[data-variant="icon"]` 写死值，不消费 `btn-height-*`） | 可见（图标点击区变小） | B1 icon 变体、B2 密码可见切换、前台顶栏右侧动作 | 随 R2 常规按钮一起缩，保持同一套点击区间；36px 仍高于 WCAG 2.5.8 的 24px 下限 |
| L-17 | 新规范图标按钮 36×36，但产品顶栏 `.theme-toggle` 现状仍 40×40（B14 注册差异） | 迁移差异（未改产品） | 前台顶栏主题切换 | 产品本体 K4 零改动；迁移 Phase ③ 决定是否把 `.theme-toggle` 并入 36×36，须签字。期间规范 36 与产品 40 并存是**已知差异**，不是笔误 |

---

# M · 执行进度跟踪

| 批次 | 内容 | 状态 | 完成日期 | 执行人 |
|---|---|---|---|---|
| ① | 引入 `design-tokens.css`，不动现有 CSS | ⬜ 未开始 | | |
| ② | 验证兼容层（注释 `styles.css` 的 `:root` 后页面不变） | ⬜ 未开始 | | |
| ③ | P0：硬编码色 A-01～A-17 | ⬜ 未开始 | | |
| ③ | P0：状态色 I-01～I-09 | ⬜ 未开始 | | |
| ③ | P0：焦点环 K-03～K-05 | ⬜ 未开始 | | |
| ③ | P0：禁用态 M1 / 原生控件 M7 / 系统深色 M12 | ⬜ 未开始 | | |
| ④ | P1：字号 B-01～B-21 + 流式标题 | ⬜ 未开始 | | |
| ④ | P1：圆角 C-01～C-18 | ⬜ 未开始 | | |
| ④ | P1：阴影 D-01～D-15 | ⬜ 未开始 | | |
| ④ | P1：组件基元 H-01～H-09 | ⬜ 未开始 | | |
| ④ | P1：新增组件 M2/M4/M6/M9/M10 | ⬜ 未开始 | | |
| ⑤ | P2：间距 E 全表 | ⬜ 未开始 | | |
| ⑤ | P2：断点 F-01～F-11 | ⬜ 未开始 | | |
| ⑤ | P2：图标 G-01～G-08 | ⬜ 未开始 | | |
| ⑥ | 清理：删除无引用别名，删除兼容层 | ⬜ 未开始 | | |

---

# N · 已知债务登记（不在本期修复，须每次评审确认仍可接受）

| # | 债务 | 影响 | 补偿措施 | 下次评估条件 |
|---|---|---|---|---|
| N-01 | 输入框描边 `#dcded9` 对白底仅 ≈1.35:1，未达 SC 1.4.11 的 3:1 | 低视力用户可能难以辨认输入区域 | 字段必有可见 label；获焦描边变 accent（5.03:1）；错误态变 danger | 若出现无障碍审计要求，改用 `#949b96` 并重评整体「轻盈感」 |
| N-02 | 占位符 3.75:1 未达 AA | 见 N-01 之外的文本可比性 | 见 A2.5 的 3 条补偿 | 若有真实无障碍诉讼/合规要求 |
| N-03 | 无 JS 时无法切换主题（只能跟随系统） | 禁用 JS 的用户不能手动选主题 | 4b 段 `prefers-color-scheme` 兜底已提供正确默认 | 不修复（架构决定） |
| N-04 | `.admin-overlay` 与 `.ds-modal` 遮罩并存（两个语义） | 认知成本 | H-02 已明确语义分工并写入规范 | 若 Drawer 下期落地，统一到 `--ds-z-scrim-local` |
| N-05 | 断点必须在 `@media` 中写字面量 | 令牌与实现可能脱节 | `tokens.json` 提供机器可读真源；评审以「是否属于 4 档」为准 | 若未来引入构建链，可用 PostCSS 生成 |
| N-06 | **现有 10 处 legacy 焦点指示器仍约 1.9:1**（`--focus-ring` 保持旧 rgba 原值） | 低视力/键盘用户的焦点位置对比不足 | 焦点环宽度 3px + offset 3px（面积足够辨识）；新组件一律用实色令牌；迁移时逐个替换为 `--ds-color-focus-ring` | 若出现无障碍审计要求，或 legacy 页面进入改造窗口 |

---


---

# O · 令牌清理与新增记录（REVISE 轮 P1-5）

## O.1 删除的悬空令牌（17 个，全域零消费）

判定方法：对 87→104 个组件令牌，在 `design-tokens.css` / `DESIGN-SYSTEM.md` / `AUDIT.md` / `tokens.json` / `design-system.css` **五个文件中做全域引用计数**，计数为 0 者为悬空。

| # | 令牌 | 删除理由 |
|---|---|---|
| 1 | `--ds-btn-disabled-bg` | **与「禁用态用 opacity」决策直接冲突**（B1 明写不换色），两个答案并存 |
| 2 | `--ds-btn-disabled-ink` | 同上 |
| 3 | `--ds-input-disabled-bg` | 同上（B2 用 `--ds-color-surface-disabled`，不经组件层） |
| 4 | `--ds-nav-item-radius` | 导航已直接用 `--ds-radius-md`，此令牌只是给同一个值取第二名字（I8 病根） |
| 5 | `--ds-nav-item-padding-y` | 同上（值已改为由 `--ds-space-8` 表达） |
| 6 | `--ds-nav-item-padding-x` | 同上（`--ds-space-10`） |
| 7 | `--ds-nav-font` | 同上（`--ds-text-md`） |
| 8 | `--ds-nav-font-sidebar` | 与 `--ds-nav-font` 同值，纯重复 |
| 9 | `--ds-nav-active-bg` | 与活文档的 `--ds-sidebar-active-bg` 语义重叠且无人使用 |
| 10 | `--ds-nav-active-ink` | 同上 |
| 11 | `--ds-sidebar-item-gap` | 值 `space-2`，导航项间距由父级 `gap` 统一控制 |
| 12 | `--ds-sidebar-group-label-ink` | 与 `--ds-color-ink-tertiary` 同值 |
| 13 | `--ds-card-padding-lg` | B14 只用 `--ds-card-padding`；大卡内距在正文表里以 `space-28` 表达即可 |
| 14 | `--ds-focus-outline` | 一次性 shorthand，无人消费 |
| 15 | `--ds-modal-z` | 与 `--ds-z-modal` 重复（z-index 阶梯已有一处真源） |
| 16 | `--ds-toast-z` | 与 `--ds-z-toast` 重复 |
| 17 | `--ds-tooltip-z` | 与 `--ds-z-tooltip` 重复 |

**保留的 3 个相关令牌**：`--ds-sidebar-active-bg` / `--ds-sidebar-active-ink`（活文档 `.nav-admin__item[aria-current="page"]` 在用，承载 C3 的 pink 义务约）、`--ds-btn-disabled-opacity`（B1 与活文档都在用）。

## O.2 新增令牌（1 个）

| 令牌 | 值 | 理由 |
|---|---|---|
| `--ds-alpha-coral-32` | `rgba(185,71,64,.32)` | 兼容层 `--focus-ring` 需要旧原值；原 alpha primitive 只有 `.28`（我自己设计的值），凑不出 `.32` |

## O.3 反向缺口修复（20 个「只有活文档在用、规范未引用」的令牌）

P1-5 排查时发现**反方向也有缺口**：20 个组件令牌在活文档中被消费，但规范正文从未提及——开发者抄规范会抄出与演示不同的写法。已通过在 B1/B2/B9/B11 的规格表/配方中引用它们修复：

| 引入位置 | 令牌 |
|---|---|
| B1 变体表 | `--ds-btn-primary-bg-hover` `--ds-btn-primary-ink` `--ds-btn-primary-shadow` `--ds-btn-secondary-bg` `--ds-btn-secondary-ink` `--ds-btn-secondary-border` `--ds-btn-secondary-border-hover` `--ds-btn-ghost-ink` `--ds-btn-ghost-ink-hover` `--ds-btn-ghost-bg-hover` `--ds-btn-danger-bg` `--ds-btn-danger-ink` `--ds-btn-danger-bg-hover` |
| B1 尺寸表 | `--ds-btn-padding-sm` `--ds-btn-padding-lg` `--ds-btn-font-sm` `--ds-btn-font-lg` |
| B2 状态表 | `--ds-input-invalid-border` |
| B9 密度表 | `--ds-table-font-dense` |
| B11 类型表 | `--ds-badge-font` |

**断言（可复跑）**：组件令牌 **87 个，双向缺口均为 0**——
- 全域零消费（悬空）：**0**
- 仅活文档消费（规范未引用）：**0**

## O.4 复跑脚本

```bash
cd docs/design-system && python3 - <<'PY'
import re
css=open('design-tokens.css').read()
sec=css.split('5 · COMPONENT 组件层')[1].split('6 · 兼容层')[0]
comp=sorted(set(m.group(1) for m in re.finditer(r'(--ds-[a-z0-9-]+)\s*:', sec)))
files={f:open(f).read() for f in ['DESIGN-SYSTEM.md','AUDIT.md','tokens.json','design-system.css']}
dang=[];onlylive=[]
for t in comp:
    c={f:len(re.findall(r'(?<![\w-])'+re.escape(t)+r'(?![\w-])',v)) for f,v in files.items()}
    if sum(c.values())==0: dang.append(t)
    elif c['DESIGN-SYSTEM.md']==0 and c['design-system.css']>0: onlylive.append(t)
print(f"组件令牌 {len(comp)} | 悬空 {len(dang)} | 仅活文档 {len(onlylive)}")
assert not dang and not onlylive, (dang, onlylive)
print("✅ 双向缺口为 0")
PY
```

> ⚠ 注意：`tokens.json` 的键是 camelCase，本脚本按 kebab 直接匹配会漏计——`tokens.json` 那一列的计数仅作参考，判据以 `DESIGN-SYSTEM.md` 与 `design-system.css` 两列为主。

---

## 附：一键自检脚本（可粘贴执行）

```bash
# 1. 硬编码色（期望仅 design-tokens.css 命中）
grep -nE '#[0-9a-fA-F]{3,8}|rgba?\(' styles.css admin.css

# 2. 裸字号（期望空）
grep -oE 'font-size: *[0-9.]+px' styles.css admin.css

# 3. 裸圆角（期望空）
grep -oE 'border-radius: *[0-9.]+px' styles.css admin.css

# 4. 裸阴影（期望空）
grep -nE 'box-shadow:[^;]*rgba' styles.css admin.css

# 5. 裸 z-index（期望空）
grep -oE 'z-index: *-?[0-9]+' styles.css admin.css

# 6. 断点白名单（期望仅 640/820/1020/1180）
grep -oE 'max-width: *[0-9]+px' styles.css admin.css | sort -u

# 7. 裸描边（期望空）
grep -oE 'stroke-width: *[0-9.]+' styles.css admin.css

# 8. 旧变量引用统计（用于判断兼容层何时可删）
grep -ohE 'var\(--(page|surface|header-bg|ink|ink-soft|muted|line|border-strong|accent|accent-dark|on-accent|focus-ring|mint|mint-ink|apricot|apricot-ink|blue-soft|blue-ink|pink-soft|pink-ink|input-bg|input-border|placeholder|danger|hover-bg|thumb-border|mark-bar|radius|radius-sm|shadow|shadow-accent|ease|shell|sidebar-w)\)' styles.css admin.css | sort | uniq -c | sort -rn
```

第 8 项全部归零 = 兼容层可以删除 = 迁移完成。
