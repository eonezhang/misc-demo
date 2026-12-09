# Micro Kernel

- **工程**：`micro-kernel`（独立工程，不依赖 `cms-server`）
- **版本基线**：`0.1.0-SNAPSHOT`
- **技术栈**：Java 25、Spring Boot 4.2.0、PF4J 3.16.1、Gradle Kotlin DSL
- **部署形态**：第一阶段为单节点、单 JVM、可信内部插件

本文是**入口与阅读地图**。设计细节按读者拆到 `docs/` 下：为什么这样设计看 ADR，运行时语义看 `docs/design/`，怎么开发插件看 `docs/plugin-development.md`，出故障怎么办看 `docs/operations.md`。

源码与本文不一致时以源码为准；发现偏差应同时修正文档，不要只改代码。

## 一句话概括

内核保留通用平台能力，业务能力放入可独立构建、安装、启停、升级、卸载的插件。插件只通过稳定的 `kernel-api` 契约和受控贡献点扩展平台，不直接修改内核状态。

## 目标与非目标

### 目标

1. 不重启内核进程即可变更业务插件。
2. 用明确的模块边界和扩展契约降低内核与插件耦合。
3. 让 REST、事件、任务、数据库迁移、权限和 UI 贡献共享一致的注册、激活与撤销语义。
4. 停止或卸载插件时原子阻止新的 REST、扩展、事件和任务工作，并等待在途工作退出。
5. 提供管理 API、安全校验、审计、健康检查和指标。
6. 用示例插件及自动化测试验证完整生命周期。

### 非目标

- 不提供 JVM 安全沙箱；插件由内部可信团队开发。
- 第一阶段不保证多节点状态一致性、分布式任务互斥或跨节点事件投递。
- 不支持同一插件多版本并行、灰度发布或自动流量切换。
- 不允许插件自行定义全局 `SecurityFilterChain` 或 `@ControllerAdvice`。
- 不动态合并插件 OpenAPI 文档。
- 普通卸载不删除插件数据库中的业务数据。
- 不以热插拔替代进程隔离、资源配额或不可信代码隔离。

## 全局结构

```mermaid
flowchart TB
    Client[HTTP 客户端 / 管理员工具]
    App[kernel-app<br/>Spring Boot 宿主]
    Mgmt[插件管理与安全<br/>安装·启停·升级·卸载·审计]
    Web[动态 MVC 与请求跟踪<br/>路由·鉴权·排空·静态资源]
    Runtime[kernel-core<br/>PluginRuntime]
    PF4J[PlatformPluginManager<br/>PF4J 生命周期与类加载]
    Registry[PluginContributionRegistry<br/>顺序应用·延迟激活·逆序撤销]
    Infra[共享基础设施<br/>事件·任务·权限·UI·Flyway·指标]
    API[kernel-api<br/>扩展点与贡献契约]
    Plugin[业务插件<br/>独立 ClassLoader + Spring 子上下文]

    Client --> App
    App --> Mgmt
    App --> Web
    Mgmt --> Runtime
    Web --> Runtime
    Runtime --> PF4J
    PF4J --> Plugin
    PF4J --> Registry
    Registry --> Infra
    Plugin --> API
    Runtime --> API
    App --> API
```

```text
kernel-app ──> kernel-core ──> kernel-api ──> PF4J
     │              │
     │              └──────────> Spring Context / JDBC / TX / Flyway
     └─────────────────────────> Spring MVC / Security / Actuator

sample-greeting-plugin ──compileOnly──> kernel-api + Spring API
build-logic ────────────────> 插件构建约定，不进入运行时依赖
```

## 文档地图

### 设计文档

| 文档 | 回答的问题 |
| --- | --- |
| [architecture.md](docs/design/architecture.md) | 模块怎么划分、谁不该做什么、类加载与依赖边界在哪 |
| [lifecycle-state-machine.md](docs/design/lifecycle-state-machine.md) | 插件有哪些状态、`FAILED` 到底算不算在服务、每个状态允许哪些操作 |
| [contribution-model.md](docs/design/contribution-model.md) | 贡献协议的四个动作怎么配合、为什么停止必须分三步 |
| [runtime-contributions.md](docs/design/runtime-contributions.md) | REST、事件、任务、迁移、权限、UI 各自的确切语义 |
| [failure-recovery.md](docs/design/failure-recovery.md) | 每种失败留下什么状态、允许的下一步是什么 |
| [security-observability.md](docs/design/security-observability.md) | 安全链、信任边界、审计与指标口径 |

### 架构决策记录

每篇 ADR 记录一个**不可逆**的决策：选了什么、否决了什么、代价是什么、什么条件下应该重新评估。

| ADR | 决策 |
| --- | --- |
| [0001](docs/adr/0001-pf4j-with-owned-spring-bridge.md) | 用 PF4J 本体，自行桥接 Spring，不引入 `pf4j-spring` |
| [0002](docs/adr/0002-per-plugin-spring-child-context.md) | 每插件一个 Spring 子上下文 |
| [0003](docs/adr/0003-kernel-first-classloading-compileOnly.md) | 内核优先类加载 + 平台依赖 `compileOnly` |
| [0004](docs/adr/0004-reversible-contribution-protocol.md) | 可逆贡献协议（apply/activate/revoke/completeRevoke） |
| [0005](docs/adr/0005-three-phase-stop-and-drain-order.md) | 停止分三阶段，扩展准入最后关闭 |
| [0006](docs/adr/0006-failed-is-not-unserviceable.md) | `FAILED` 表示诊断状态，不代表停止服务 |
| [0007](docs/adr/0007-plugin-schema-by-sha256.md) | 插件 schema 由 SHA-256 派生 |
| [0008](docs/adr/0008-forward-only-migration.md) | 数据库迁移只向前，不自动降级 |
| [0009](docs/adr/0009-deny-by-default-plugin-endpoints.md) | 插件端点默认拒绝，必须显式声明访问策略 |
| [0010](docs/adr/0010-single-node-first.md) | 第一阶段单节点，不为集群化提前付费 |

### 面向不同角色

| 角色 | 从这里开始 |
| --- | --- |
| 维护内核 | [architecture.md](docs/design/architecture.md) → [contribution-model.md](docs/design/contribution-model.md) → ADR |
| 开发插件 | [plugin-development.md](docs/plugin-development.md) → [runtime-contributions.md](docs/design/runtime-contributions.md) |
| 运维部署 | [operations.md](docs/operations.md) → [failure-recovery.md](docs/design/failure-recovery.md) → [lifecycle-state-machine.md](docs/design/lifecycle-state-machine.md) |
| 评审设计 | `docs/adr/` 全量 |

### 实施计划

任务拆分与验收标准见 [Backlog](backlog/2026-12-01-spring-boot-pf4j-microkernel.md)。文档描述**当前代码体现的语义**，Backlog 描述**尚未完成的能力**；两者不可互相替代。

## 核心概念速查

| 概念 | 含义 |
| --- | --- |
| Kernel / Host | Spring Boot 宿主应用及其共享基础设施 |
| `kernel-api` | 内核与插件共享的稳定契约，不含 Web 或运行时实现 |
| Plugin | 具有唯一 ID、版本和入口类的 PF4J 插件归档 |
| Extension | 实现 PF4J `ExtensionPoint` 的同步业务扩展 |
| Contribution | 插件向平台注册的 REST、事件、任务、权限、UI 或迁移资源 |
| Plugin Context | 每个插件独立的 Spring 子 `ApplicationContext` |
| Contribution Handler | 发现某类插件 Bean，返回可激活、可撤销的贡献句柄 |
| Plugin Runtime | 面向内核与管理层的插件生命周期入口 |

## 设计原则

1. **PF4J 与 Spring 分工明确**：PF4J 负责发现、描述符、依赖、类加载、扩展发现和插件状态；平台自行桥接 Spring 上下文及 Web 等资源。
2. **共享类型只有一份**：`kernel-api`、PF4J、Spring 等平台类型由宿主提供，插件以 `compileOnly` 依赖，避免跨类加载器的类型不兼容。
3. **所有动态资源都有所有者**：注册表按 `pluginId` 记录贡献，停止时只撤销属于该插件的资源。
4. **准备与开放流量分离**：贡献先校验和准备，再统一 `activate`，避免半初始化插件提前接收工作。
5. **失败可诊断、可收敛**：启动失败撤销已完成步骤；停止失败恢复仍可用的贡献并保留失败插件，禁止卸载，允许同代次重试。
6. **数据迁移只向前**：代码回滚不等于数据库回滚，已提交迁移后的失败必须进入前向修复路径。

## 当前限制

以下事项不能根据现有代码视为已完成，详见 [Backlog](backlog/2026-12-01-spring-boot-pf4j-microkernel.md)：

1. 期望状态未持久化，重启对账依赖 PF4J 插件目录。
2. 上传预检未完整重放内核版本与插件依赖约束。
3. 共享依赖的归档检查只覆盖三个包前缀，类加载策略未显式覆写。
4. SHA-256 只是完整性记录，没有签名验证。
5. `.staging` / `.backups` 残留与中途崩溃的恢复流程未定义。
6. 类加载器回收缺长期热插拔验证。
7. 事件与任务仅支持单节点进程内语义。
8. 失败插件会让健康组件 `DOWN`，未与宿主存活解耦。
9. UI 清单缺 schema 版本与路由冲突策略。
10. REST 路径不含版本段，升级窗口内该插件路由全部 `404`（已记录，暂不引入并行版本）。
11. 扩展、事件、任务的停止等待时间硬编码为 10 秒，不可配置。