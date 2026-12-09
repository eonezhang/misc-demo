# 部署手册

本文描述 Shell 与各 Remote 的构建、发布与回滚流程。

版本兼容规则（什么变了需要重建谁）见 [design/compatibility.md](design/compatibility.md)，本文只管操作步骤。

## 1. 构建顺序

```text
packages/*（contracts → kernel → plugin-sdk → ui）
  → plugins/greeting → plugins/fixtures/dependent → apps/shell
```

- Workspace 包变更 → 先重建包 → 再重建 Remote → 最后重建 Shell
- 单仓命令：`pnpm run build:all`（由 pnpm workspace 拓扑编排）

顺序不能颠倒：Remote 在构建期协商 shared 依赖，Shell 在运行时注入实例。先发 Shell 而 Remote 未重建，会出现版本窗口。

## 2. 产物与校验

| 产物 | 校验点 |
| --- | --- |
| `apps/shell/dist/index.html` + `config/plugins.json` | 存在；清单通过 schema / semver / URL 校验 |
| `plugins/*/dist/mf-manifest.json` | `remoteEntry.type === 'this'`；`publicPath` 指向部署 origin |
| `plugins/*/dist/static/js/mkfe-<id>-<ver>.*.js` | 文件名匹配 remote name |

CI（`.github/workflows/ci.yml`）在每次 push / PR 全量执行：

```text
frozen install → lint → typecheck → unit → build → 产物检查 → Chromium E2E
```

> **lint 这一步目前是空壳**。8 个包里的 `"lint": "echo \"lint ... via root\""`，仓内没有 `eslint.config.js`，CI 的 Lint step 恒绿、不提供任何保护。架构边界（依赖方向、contracts 零运行时依赖）**全靠人工评审**。见 [design/known-gaps.md](design/known-gaps.md#gap-a1)。

## 3. 部署模型

| 部分 | 形态 | 说明 |
| --- | --- | --- |
| Shell | 静态托管（任意 CDN） | `config/plugins.json` 必须与 Shell 同源 |
| Remote | 各插件独立 origin | `output.assetPrefix` 必须是最终公开 origin（生产通过 `MKFE_DEPLOY_URL` 注入） |

`plugins.json` 里的 `entry` 是**完整 URL**（跨域 remote）。origin 必须列入 Shell 的 `trustedOrigins` 精确列表，否则整份清单被拒绝。

> 这一条是系统最高的权限边界：能改 `plugins.json` 的人，等价于能在宿主页面执行任意 JS。详见 [ADR-0004](adr/0004-manifest-is-untrusted.md)。

## 4. 发布流程

1. `pnpm run build:all`
2. 各 `dist/` 上传到对应 origin（Shell、greeting、dependent 三处独立发布）
3. 更新 `config/plugins.json`（版本或 entry 变化时）
4. 验证（见下节）

## 5. 验证

```bash
pnpm run build:all
pnpm run preview:all    # 三服务 preview（3000/3001/3002，真实生产产物）
npx playwright test     # 17 个 E2E
```

手工验收清单：

| 检查 | 期望 |
| --- | --- |
| 打开 Shell 首页 | 插件导航出现 |
| 深链 `/plugins/greeting/home` 直接刷新 | 直达该页，不白屏 |
| 深链 `/plugins/unknown/x` | 显示"该插件不可用"，不白屏 |
| 浏览器 console | 零 error |

> **启动耗时需要注意**：激活是**严格的串行**（`bootstrap.ts` 的 `activateAll` 是 `for await`），总耗时 = Σ(每个插件的加载 + 激活)。配合 `loadTimeoutMs = 10s` 与 `activateTimeoutMs = 15s`，N 个插件的**理论最坏**是 `N × 25 秒`。3 个插件最坏 75 秒。
>
> 代码里 `loadConcurrency` 字段有声明，但**没有任何读取点**——它不是可调参数，调了也没用。见 [design/known-gaps.md](design/known-gaps.md#gap-a3)。

## 6. 升级与回滚

### 6.1 插件升级

```text
新版本 → 新 remote name（mkfe-<id>-<newVersion>）→ 独立部署
       → 更新清单 entry → 用户刷新页面生效
```

旧版本产物**保留**，回滚即把 `entry` 指回旧 URL。不需要重新构建。

> 回滚后**已激活的插件不会自动降级**，需要用户刷新页面。清单热更新不在支持范围内（`registerDiscovery` 只在 bootstrap 调用一次）。

### 6.2 依赖升级

```text
改 pnpm-workspace.yaml catalog（SSOT）
  → 重建全部 Remote
  → 重建 Shell
  → 一起发布
```

漏掉任何一步都会导致 Remote 回退到自身的依赖副本。

> **workspace 包有个额外陷阱**：`contracts` / `plugin-sdk` / `ui` 的注入实例写在 `HOST_WORKSPACE_LIBS`（`apps/shell/src/federation/runtime.ts`），**不从 SSOT 派生**，版本硬编码为 `'0.1.0'`。新增 workspace 包必须手动加一行，否则插件侧会静默双实例。见 [design/known-gaps.md](design/known-gaps.md#gap-d1)。

### 6.3 Shell 升级

直接发布。插件不感知——**但仅在 Shell 内部实现变更时成立**。若同时改了 `kernelApi` 或 shared 依赖，插件必须重建或适配。

## 7. 环境变量

| 变量 | 用途 | 默认 |
| --- | --- | --- |
| `MKFE_DEPLOY_URL` | Remote 构建的 `output.assetPrefix` | `http://localhost:<port>` |
| `CI` | Playwright 不复用本地服务（CI 必须为 `true`） | — |

## 8. 故障速查

| 现象 | 首查 |
| --- | --- |
| Shell 白屏，页面显示初始化错误 | 清单校验（schema / kernelApi / entry origin） |
| 插件导航有，点进去不可用 | remote 加载失败 / 身份不匹配，查 console |
| 插件页面永远"加载中" | `plugin-sdk` 是否双实例（`SHARED_DEPENDENCIES` 与 `HOST_WORKSPACE_LIBS` 是否都含该包） |
| 菜单链接丢了路径参数 | `navigation.register` 写在了 `routes.register` 之前 |
| 插件样式部分缺失 | 新页面文件漏加 `@source` |
| 启动很慢 | 串行激活，属已知限制，无配置项可调 |

按错误码定位见 [design/lifecycle-and-failure.md](design/lifecycle-and-failure.md#4-失败矩阵)。

## 相关

- [design/compatibility.md](design/compatibility.md) 版本线与升级顺序
- [design/known-gaps.md](design/known-gaps.md) 串行激活、shared 不对称、lint 空壳
- [design/contracts.md](design/contracts.md) 清单校验规则
- [ADR-0004](adr/0004-manifest-is-untrusted.md) 为什么清单按不可信输入处理