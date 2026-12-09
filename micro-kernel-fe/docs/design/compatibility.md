# 兼容性与版本演进

- 状态：现行（对应 `0.1.0`）
- 相关：[ADR-0001](../adr/0001-minimal-frozen-contract.md)、[ADR-0005](../adr/0005-shared-singleton-by-factory.md)、[deployment.md](../deployment.md)

本文约定各层的版本兼容规则与升级路径。**它回答"什么变了需要重建谁"**，构建与发布的具体步骤见 [deployment.md](../deployment.md)。

## 1. 三条独立的版本线

系统里有三个**互不相干**的版本号，混淆是最常见的错误来源：

| 版本线 | 承载物 | 谁声明 | 不匹配时 |
| --- | --- | --- | --- |
| `KERNEL_API_VERSION` | `PluginContext` 能力集 | 宿主 `packages/contracts` | 拒绝整份清单 |
| 插件 `version` | 插件产物本身 | 插件 `definePlugin` + 清单 | `IDENTITY_MISMATCH` |
| shared 依赖版本 | React / Redux / i18next 等 | `pnpm-workspace.yaml` catalog | 回退下载自身副本 |

三者之中只有第一条是**强校验**：`kernelApi` 不满足直接拒绝整份清单，任何 Remote 代码都不会执行。

## 2. kernelApi：能力契约的语义化版本

`KERNEL_API_VERSION` 当前为 `1.0.0`（`packages/contracts/src/discovery.ts`）。

`manifest.ts` 用 `semver.satisfies(KERNEL_API_VERSION, d.kernelApi)` 校验，失败抛 `VERSION_INCOMPATIBLE`。

### 2.1 什么时候进位

| 变更 | 进位 | 例 |
| --- | --- | --- |
| 新增可选字段、新增能力 | **MINOR** | `PluginContext` 加 `context.notifications` |
| 新增贡献面 | **MINOR** | 新增第六类贡献 |
| 放宽既有校验 | **MINOR** | `order` 允许负数 |
| 改签名、删能力、收紧校验 | **MAJOR** | `register()` 参数结构变化 |
| 改已有字段语义 | **MAJOR** | `path` 从相对变绝对 |

**判据**：老插件不改一行代码，在新宿主上行为是否完全不变？是 → MINOR，否 → MAJOR。

### 2.2 为什么插件必须写 range

写精确版本 `kernelApi: '1.0.0'` 意味着宿主升到 `1.1.0`（纯 additive）时该插件被拒绝——这是自伤。规则是**一律用 `^1.0.0`**。

还有一处需要注意：`contracts/src/discovery.ts` 导出的 `KERNEL_API_SUPPORTED_RANGE = '^1.0.0'` **是死常量，无任何引用**。真正的校验用的是 `satisfies(KERNEL_API_VERSION, 插件声明的 range)`，方向是"宿主版本是否落在插件 range 内"，不是"插件 range 是否落在宿主支持区间内"。见 [known-gaps.md](known-gaps.md#gap-b4)。

## 3. 插件版本与 remote name

remote name = `mkfe-<pluginId>-<version>`，由 `remoteNameOf()` 派生，版本号里的非 `[0-9A-Za-z.-]` 字符替换为 `-`。

### 3.1 升级必须换 remote name

```text
mkfe-greeting-1.0.0  →  mkfe-greeting-1.1.0
```

`registerRemotes` 用 `force: false`，**同名 remote 的重复注册是幂等 no-op**——这是为了禁止运行时覆盖正在使用的 remote。因此升级只能靠换名。

这个约束带来一个直接好处：**回滚不需要重新构建**。旧版本的产物仍在原 origin，把清单 `entry` 指回去即可。

### 3.2 回滚的实际语义

- Shell **不缓存** remote 模块（每次激活走 `loadRemote`），所以清单改回旧 `entry` 后，下一次页面加载即生效。
- 但**已激活的插件不会自动降级**——回滚后需要刷新页面。清单热更新不在支持范围内（`registerDiscovery` 只在 bootstrap 调用一次）。

> **一处需要注意的偏差**：如果将来做清单热更新，对已 `active` 的记录只会执行 `record.descriptor = descriptor`，不会重新加载，`snapshot()` 会报新版本而实际跑旧代码。见 [known-gaps.md](known-gaps.md#gap-c5)。

## 4. Shared 依赖协商

`SHARED_DEPENDENCIES`（`packages/plugin-sdk/src/federation.ts`）是唯一 SSOT。

### 4.1 协商规则

| 情形 | 行为 |
| --- | --- |
| 版本满足 `requiredVersion` | 用宿主实例（`from: mkfe-shell`），不重复下载 |
| 版本不满足 | Remote 回退下载自身 async chunk |
| 宿主未提供该包 | 同上，Remote 用自己的副本 |

最后一行是危险的：对**有模块级状态**的包（`plugin-sdk` / `contracts`），双实例会导致静默失效。

### 4.2 两类 shared 的不对称

| 类别 | 来源 | 版本 |
| --- | --- | --- |
| 外部依赖（react / redux / i18next…） | `SHARED_MODULE_VERSIONS` + 静态 import 实例 | 真实安装版本 |
| workspace 包（`contracts` / `plugin-sdk` / `ui`） | `HOST_WORKSPACE_LIBS`，**手写** | 固定 `'0.1.0'` |

`HOST_WORKSPACE_LIBS` 不从 SSOT 派生。新增 workspace 包必须两处都改，漏改 `HOST_WORKSPACE_LIBS` → 插件侧静默双实例。这是本项目最脆弱的耦合点，见 [known-gaps.md](known-gaps.md#gap-d1) 与 [isolation-and-sharing.md](isolation-and-sharing.md#3-为什么-plugin-sdk-必须是-singleton)。

### 4.3 升级 shared 的顺序

```text
1. 改 pnpm-workspace.yaml catalog（版本唯一来源）
2. 重建全部 Remote（各自重新协商）
3. 重建 Shell（注入新实例）
4. 三者一起发布
```

顺序不能颠倒：先发 Shell 而 Remote 未重建，会在协商期出现版本窗口，Remote 可能回退到自身副本。

## 5. Shell 与插件的解耦边界

| Shell 变更 | 插件要做的事 |
| --- | --- |
| 内部实现重构 | 无 |
| 新增 `PluginContext` 能力（MINOR） | 无（可选使用） |
| 升级 shared 依赖 | 重建（重新协商） |
| `kernelApi` MAJOR | 必须适配 |
| 改五层命名空间规则 | 必须适配（属 MAJOR） |

**"Shell 升级插件不感知"只在内部实现变更时成立**，涉及 shared 与 kernelApi 时插件必须重建或适配。

## 6. 浏览器与工具链

| 项 | 要求 |
| --- | --- |
| 浏览器 | evergreen / ES2022（React 19 的下限） |
| Node | ≥ 24（`engines` 约束） |
| pnpm | ≥ 12（workspace + catalog 依赖） |
| 构建 | rsbuild 2（rspack 内核）+ `@module-federation/rsbuild-plugin` 2.9.x |
| E2E | Playwright 固定版本，Chromium |

E2E 只在 Chromium 上验证。Firefox / Safari 未被任何门禁覆盖——这是真实的兼容性盲区，不是"已验证通过"。

## 7. 版本不兼容的排查顺序

出现"插件加载不出来"时，按以下顺序排查（每一步都可能单独导致失败）：

```text
1. 清单 schemaVersion 是否等于 DISCOVERY_SCHEMA_VERSION
2. kernelApi range 是否满足 KERNEL_API_VERSION
3. 插件 version 是否与清单一致（IDENTITY_MISMATCH）
4. entry origin 是否在 trustedOrigins
5. shared 依赖是否被当作独立副本（检查是否双实例）
```

前三步在 Remote 代码执行前就会拒绝，错误码明确；后两步更隐蔽，尤其第五步**没有任何报错**。

## 相关

- [contracts.md](contracts.md) 契约面与五类贡献格式
- [deployment.md](../deployment.md) 构建顺序、发布与回滚步骤
- [isolation-and-sharing.md](isolation-and-sharing.md) 共享注入链路与泄漏点
- [known-gaps.md](known-gaps.md#gap-d1) shared 声明与宿主注入不同源
- [ADR-0005](../adr/0005-shared-singleton-by-factory.md) 为什么 `lib` 必须是工厂