# 贡献模型与三态机

- 状态：现行（对应 `0.1.0-SNAPSHOT`）
- 相关：[ADR-0004](../adr/0004-reversible-contribution-protocol.md)、[ADR-0005](../adr/0005-three-phase-stop-and-drain-order.md)、[runtime-contributions.md](runtime-contributions.md)

## 1. 为什么需要一套统一协议

插件注册的资源形态差异很大：MVC 路由是同步的、事件监听是异步的、任务是周期性的、权限和 UI 是纯内存查表、数据库迁移是不可逆的。如果每个子系统各自实现"注册"和"注销"，必然出现三类不一致：

1. 停止顺序不一致，产生"路由已撤但任务还在跑"这类半停状态。
2. 启动失败时回滚不完整，残留部分注册。
3. 某些子系统可以恢复、某些不能，失败后的可用性判断失去统一口径。

统一协议把差异收敛到**四个动作的语义**上，把"顺序"和"失败处理"提到注册表层统一负责。

## 2. 两个接口

### 2.1 PluginContributionHandler

```java
int order();

PluginContribution apply(String pluginId, ConfigurableApplicationContext pluginContext);
```

- `order()` 决定处理器之间的执行顺序，升序。
- `apply()` 负责**发现、校验并准备**贡献：扫描插件 Bean、验证声明合法性、构造句柄，但**不能让贡献对外可见或接收工作**。

### 2.2 PluginContribution

```java
void activate();
void revoke();
void restore();
void completeRevoke();
default boolean hasCommittedChanges() { return false; }
```

四个动作构成两组：

| 组 | 动作 | 允许失败 | 可逆 |
| --- | --- | --- | --- |
| 准入组 | `activate()` / `revoke()` / `restore()` | 可以 | 是 |
| 清理组 | `completeRevoke()` | 可以 | 否 |

`restore()` 只在"撤销失败且上下文仍存活"时被调用，语义是**把暂停的贡献重新开放准入**，不负责重建已销毁的东西。

`completeRevoke()` 只在所有贡献都 `revoke()` 成功后执行，语义是**不可逆的最终清理**（注销 MVC 映射、关闭调度注册、从总线移除订阅）。

`hasCommittedChanges()` 用于标记"不能随代码一起回滚"的变更。当前只有 `PluginMigrationContributionHandler` 返回 `true`（`PluginMigrationContributionHandler.java:73-76`）。

## 3. 处理器顺序

| order | 处理器 | 贡献 | activate | revoke | completeRevoke |
| ---: | --- | --- | --- | --- | --- |
| 10 | `PluginMigrationContributionHandler` | Flyway 迁移 | 无动作 | 无动作 | 无动作 |
| 50 | `PluginPermissionContributionHandler` | 权限点 | 注册权限 | 注销 | 无动作 |
| 100 | `PluginEventContributionHandler` | 事件监听 | 订阅 | 暂停并排空 | 从总线移除 |
| 200 | `PluginJobContributionHandler` | 定时任务 | 调度 | 暂停并排空 | 移除注册 |
| 250 | `PluginUiContributionHandler` | UI 清单 | 注册条目 | 注销 | 无动作 |
| 300 | `PluginRestContributionHandler` | MVC 映射 | 开放请求准入 | 排空请求 | 注销映射 |

排序依据：

- **迁移最先（10）**：后续任何子系统开放前，数据结构必须就绪。
- **权限先于 REST（50 < 300）**：`@RequiresPermission` 的校验依赖权限已声明，否则请求会被判为"未声明的权限"。
- **REST 最后撤销（逆序时最先暂停）**：HTTP 请求是最主要的工作入口，必须最先停止接纳，且必须等到全部在途请求退出后才能注销映射。

## 4. 代次（Generation）与三态机

注册表为每个插件维护一个 `Generation`，内部条目只有三种状态（`PluginContributionRegistry.java:292-296`）：

```text
ACTIVE ──revoke()──> PAUSED ──completeRevoke()──> COMPLETED
   ↑                    │
   └────restore()───────┘
```

`COMPLETED` 是终态，**不可回到 `ACTIVE`**。这条约束支撑了关键判定：

```java
// 只要有一个条目已 COMPLETED，整个代次就不能恢复
private static boolean isRestorable(Generation generation) {
    return generation.entries.stream().noneMatch(entry -> entry.state == State.COMPLETED);
}
```

（`PluginContributionRegistry.java:143-145`）

为什么必须这样：`completeRevoke()` 里做的清理（如关闭线程池、移除 MVC 映射）是不可重建的。如果允许部分条目回到 `ACTIVE`，会出现"路由已注销但代次报告健康"的情况——比直接不可服务更危险。

### 4.1 Generation 的发布状态

除条目状态外，`Generation` 还携带四个 `volatile` 标志（`PluginContributionRegistry.java:298-311`）：

| 标志 | 含义 |
| --- | --- |
| `activated` | 全部条目首次 `activate` 成功过 |
| `stopping` | 正在执行撤销或清理 |
| `paused` | 全部条目已 `revoke` 成功，未清理 |
| `restorationFailed` | 恢复过程中有失败，代次不可服务 |

`isActive()` 要求四个标志全部"干净"：

```java
generation.activated && !generation.stopping && !generation.paused && !generation.restorationFailed
```

这四个字段是 `volatile` 而非普通字段，因为 `isActive()` 和 `isCleanupIncomplete()` 会被锁外读取（管理 API、健康检查、请求跟踪）。

### 4.2 条目上的两个辅助标志

```java
boolean revokeAttempted;      // 已经调用过 revoke 并失败
boolean completionAttempted;  // 已经调用过 completeRevoke 并失败
```

它们用于精确判断恢复哪些条目（`PluginContributionRegistry.java:179-196`）：

- 状态仍是 `ACTIVE` 且两个标志都为假 → 从没被碰过，跳过。
- 状态是 `PAUSED` → 必须 `restore()`。
- 状态是 `COMPLETED` → 无法恢复，标记 `restorationFailed`。

`completionAttempted` 单独存在的理由：一个条目可能在 `completeRevoke()` 抛出异常后仍处于 `PAUSED`（状态未改），但它已经被部分清理了，恢复它比不恢复更危险。

## 5. 四个阶段的失败语义

### 5.1 apply 阶段

```java
try {
    parentContext.getBeansOfType(PluginContributionHandler.class).values().stream()
        .sorted(Comparator.comparingInt(PluginContributionHandler::order))
        .map(handler -> handler.apply(pluginId, pluginContext))
        .forEach(contribution -> { generation.entries.add(new Entry(contribution)); ... });
} catch (RuntimeException exception) {
    generation.committed |= findCause(exception, PluginMigrationCommittedException.class) != null;
    throw compensateFailedStart(generation, exception);
}
```

关键点：`forEach` 里逐个加入 `entries`，因此**失败时 `entries` 只包含已成功的部分**。补偿只需处理这些，不需处理未执行的处理器。

### 5.2 activate 阶段

```java
try {
    generation.entries.forEach(entry -> entry.contribution.activate());
} catch (RuntimeException exception) {
    throw compensateFailedStart(generation, exception);
}
```

此时 `entries` 是完整列表，但可能只有前几个 `activate` 成功。补偿通过条目状态判断：状态是 `ACTIVE` 的才撤销。**未激活的条目状态也是 `ACTIVE`**（`Entry` 的默认值），因此它们也会收到 `revoke()`。

这就是"贡献实现必须让 `revoke()` 幂等"的根源——它可能在从未 `activate()` 的情况下被调用。

### 5.3 revoke 阶段

```java
for (int index = generation.entries.size() - 1; index >= 0; index--) {
    Entry entry = generation.entries.get(index);
    if (entry.state == State.PAUSED) continue;      // 上次已成功，跳过
    try {
        entry.contribution.revoke();
        entry.state = State.PAUSED;
    } catch (RuntimeException exception) {
        entry.revokeAttempted = true;
        throw failOrRestore(generation, exception);
    }
}
```

两个行为要点：

- **`PAUSED` 条目跳过**：支持重试停止而不重复调用已成功的 `revoke()`。
- **失败立即中断并恢复**：不做"尽力撤销剩余"的尝试。因为按逆序撤销意味着后面的条目依赖前面的仍在工作。

### 5.4 completeRevoke 阶段

```java
for (int index = generation.entries.size() - 1; index >= 0; index--) {
    Entry entry = generation.entries.get(index);
    if (entry.state == State.COMPLETED) continue;   // 上次已成功，跳过
    try {
        entry.contribution.completeRevoke();
        entry.state = State.COMPLETED;
    } catch (RuntimeException exception) {
        entry.completionAttempted = true;
        throw failOrRestore(generation, exception);
    }
}
generations.remove(pluginId, generation);           // 全部成功才移除代次
```

同样支持跳过已成功的条目，因此重试停止不会重复执行不可逆清理。

## 6. failOrRestore 的两种分支

`failOrRestore` 是撤销失败的统一出口，但它有两种模式（`PluginContributionRegistry.java:174-203`）：

### 6.1 未 activate 过（启动阶段失败）

```java
if (!generation.activated) {
    generation.restorationFailed = true;
    return new PluginRevocationException(generation.pluginId, failure);
}
```

**不尝试恢复**。启动失败时插件从未对外服务，"恢复"没有意义，直接标记不可服务让上层关闭上下文。

### 6.2 已 activate 过（停止阶段失败）

```java
for (Entry entry : generation.entries) {
    if (entry.state == State.COMPLETED) { generation.restorationFailed = true; continue; }
    if (entry.state == State.ACTIVE && !entry.revokeAttempted && !entry.completionAttempted) continue;
    try {
        entry.contribution.restore();
        entry.state = State.ACTIVE;
        entry.revokeAttempted = false;
        entry.completionAttempted = false;
    } catch (RuntimeException restoreFailure) {
        generation.restorationFailed = true;
        failure.addSuppressed(restoreFailure);
    }
}
if (!generation.restorationFailed) generation.paused = false;
```

三条规则：

1. **已 `COMPLETED` 的条目阻止恢复**：标记 `restorationFailed` 并继续遍历，让所有失败原因都进入 suppressed 链。
2. **从未被触碰的 `ACTIVE` 条目跳过**：不需要恢复。
3. **只有全部恢复成功才清 `paused`**：否则代次继续报告不可服务。

`paused` 的清零是有意保守的：即使只有一个条目恢复失败，整个代次也不宣称可用。宁可少服务，不可半服务。

## 7. compensateFailedStart

启动失败补偿比停止失败多两件事（`PluginContributionRegistry.java:205-253`）：

1. **先批量计算 `committed`**：遍历所有条目收集 `hasCommittedChanges()`，不因某个条目失败而中断。
2. **两轮遍历**：第一轮 `revoke()`（准入撤销），第二轮 `completeRevoke()`（清理）。任一阶段出现失败即设 `restorationFailed`，第二轮直接 `break`。

失败时的返回值优先级：

```java
if (committed)            return PluginMigrationCommittedException;  // 最高优先
if (restorationFailed)    return PluginRevocationException;
generations.remove(...);  return failure;                            // 完全补偿，移除代次
```

`committed` 优先于 `restorationFailed`，因为前者的处置方式完全不同：迁移已提交意味着不能简单重试启动，必须前向修复。

`restorationFailed` 时**不移除代次**，上下文和句柄全部保留，供后续重试停止使用。

## 8. 重试停止的复用语义

重试停止复用原贡献句柄，**不重新执行 `apply()`、`activate()` 或 Flyway 迁移**（`PluginContributionRegistry.java` 各循环的 `PAUSED` / `COMPLETED` 跳过逻辑）。

这意味着：

| 场景 | 重试时会发生什么 |
| --- | --- |
| 上次 `revoke` 在条目 3 失败，条目 4、5 已 `PAUSED` | 从条目 5 继续，跳过 4、5，重试 3 |
| 上次 `completeRevoke` 在条目 2 失败，条目 5、6 已 `COMPLETED` | 跳过 5、6，重试 2 |
| 上次 `revoke` 成功但 `completeRevoke` 未开始 | 跳过全部 `revoke`，直接执行清理 |

幂等性是这套复用能够成立的前提。每个 `PluginContribution` 实现都必须保证：

- 重复 `revoke()` 不产生副作用（如重复关闭已关闭的线程池）。
- 重复 `completeRevoke()` 不抛异常（如重复注销不存在的映射）。
- `restore()` 后再次 `revoke()` 与首次 `revoke()` 行为一致。

## 9. 新增贡献类型的检查清单

引入第七类贡献时，必须明确回答：

1. **order 放在哪**？依据是它的激活依赖什么、撤销时谁必须后停。
2. **`apply()` 是否真的只做准备**？任何"对外可见"的动作都属于 `activate()`。
3. **`revoke()` 是否等待在途工作**？不等待的 `revoke()` 会让 `completeRevoke()` 关闭资源时踩到仍在运行的代码。
4. **`restore()` 能否重建**？如果底层资源只能关闭不能重开，`restore()` 应抛异常而非假装成功——让代次整体不可服务比半恢复安全。
5. **`revoke()` / `completeRevoke()` 是否幂等**？
6. **是否需要 `hasCommittedChanges()`**？只要产生不可回滚的外部副作用（写库、发消息、调外部 API）就必须返回 `true`。
7. **失败注入测试**：在 `apply`、`activate`、`revoke`、`completeRevoke` 四处分别注入失败，验证逆序撤销与恢复。