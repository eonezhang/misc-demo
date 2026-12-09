# micro-kernel-fe

React 19 微内核前端框架 monorepo：Shell 宿主 + 可独立构建/部署的插件 Module Federation Remote。

## 架构一览

```text
micro-kernel-fe/
├── apps/shell/                  # 宿主应用（:3000）—— 唯一 createInstance 位置
├── plugins/
│   ├── greeting/                # 完整示例插件（:3001）：路由/导航/Redux/RTK Query/i18n
│   └── fixtures/dependent/      # 依赖拓扑 fixture（:3002）：声明 dependsOn greeting
├── packages/
│   ├── contracts/               # 冻结契约：发现清单 schema、PluginDefinition、PluginContext 能力接口
│   ├── kernel/                  # 运行时内核：清单校验、拓扑排序、激活事务、快照订阅
│   ├── plugin-sdk/              # definePlugin + SHARED_DEPENDENCIES（shared 单例 SSOT）
│   ├── ui/                      # 宿主提供共享组件（ShellLayout、PluginErrorBoundary）
│   └── test-support/            # 测试工具（fake loader、贡献录制器）
├── tooling/
│   ├── scripts/compat-smoke.mjs # 发布回滚兼容冒烟
│   └── testing/                 # 共享 vitest 配置
├── tests/e2e/                   # Playwright E2E（4 spec，真实生产 preview 三服务）
└── docs/                        # 入口 + design/（语义）+ adr/（决策）+ how-to
```

## 快速开始

前置：Node ≥ 24、pnpm ≥ 12。

```bash
pnpm install                # workspace 安装（catalog 统一依赖版本）

pnpm run build:all          # 拓扑构建：packages → remotes → shell（必须遵守顺序）
pnpm run preview:all        # 起三个生产 preview：:3000 / :3001 / :3002
```

打开 http://localhost:3000 —— 导航应出现 Greeting / History / Dependent Panel / Home。

## 常用命令

| 命令 | 用途 |
| --- | --- |
| `pnpm run dev` | 仅 Shell dev 模式 |
| `pnpm run dev:all` | 三端 dev 模式并行 |
| `pnpm run typecheck` | 7 包 TypeScript 全量检查 |
| `pnpm run lint` | ESLint（含包依赖边界规则） |
| `pnpm run test:unit` | Vitest 单测（根 projects 调度，66 用例） |
| `pnpm run test:e2e` | 生产构建 + Playwright E2E（17 用例） |
| `pnpm run test:coverage` | 单测覆盖率 |
| `pnpm run build:packages` / `build:remotes` / `build:shell` | 分层构建 |
| `pnpm run clean` | 清理各包产物 |

## 核心概念

### 插件生命周期

```text
发现清单 plugins.json（同源、no-store）
  → 清单校验（schemaVersion / 信任 origin / semver kernelApi / 依赖拓扑）
  → registerRemotes（force:false，幂等）
  → loadRemote('<remote>/plugin')
  → isPluginDefinition 契约校验
  → 激活事务：buffer 贡献 → 校验 → 原子发布（失败全量回滚）
  → active（导航/路由/Redux/RTK Query/i18n 生效）
```

- 插件失败（加载/校验/激活）只影响自身，Shell 与其他插件不受影响
- 停用走对称 disposer 撤销链，五类贡献全部回收
- 依赖（`dependencies: [{id, range}]`）在激活前解析为拓扑序，环/缺失在加载代码前被拒绝

### 命名空间隔离

| 层 | 规则 |
| —— | —— |
| 路由 | `/plugins/<id>/**` |
| Redux | `plugins.<id>` 命名空间，停用即删除 |
| RTK Query | endpoint 前缀 `mk<Id>_`、tag `plugin:<id>` |
| i18n | namespace `plugin:<id>` |
| CSS | `[data-plugin]` 属性 + Tailwind source 隔离 |

### 共享单例协商

宿主静态引入 react / react-dom / redux / RTK / i18next 及 workspace 包，以 **factory 语义**（`lib: () => module`）注入 runtime shared；Remote consume 时协商命中宿主实例，避免重复下载与双实例。

## 目录导航

- 架构入口与阅读地图：[docs/micro-kernel-fe.md](docs/micro-kernel-fe.md)
- 设计文档（运行时语义）：[docs/design/](docs/design/)
- 架构决策记录：[docs/adr/](docs/adr/)
- **已知缺口（文档与代码偏差）**：[docs/design/known-gaps.md](docs/design/known-gaps.md)
- 插件开发指南：[docs/plugin-authoring.md](./docs/plugin-authoring.md)
- 契约冻结文档：[docs/design/contracts.md](./docs/design/contracts.md)
- 版本兼容策略：[docs/design/compatibility.md](./docs/design/compatibility.md)
- 构建部署手册：[docs/deployment.md](./docs/deployment.md)

## 验证状态

| 门禁 | 结果 |
| --- | --- |
| typecheck / lint | 7 包全绿 |
| 单测 | 66/66（contracts 13 · kernel 27 · plugin-sdk 10 · ui 7 · shell 9） |
| E2E | 17/17（CI 模式真实生产构建三服务） |
| 兼容冒烟 | 3/3（回滚 / reload / 坏清单不白屏） |

CI：`.github/workflows/ci.yml` —— frozen install → lint → typecheck → unit → build → 产物检查 → Chromium E2E。
