# 失败恢复矩阵

- 状态：现行（对应 `0.1.0-SNAPSHOT`）
- 相关：[lifecycle-state-machine.md](lifecycle-state-machine.md)、[contribution-model.md](contribution-model.md)、[operations.md](../operations.md)

本文回答一个问题：**某种故障发生后，系统处在什么状态，下一步允许做什么。**

## 1. 三类失败，三种收场

| 类别 | 判据 | 收场方式 |
| --- | --- | --- |
| 可完全回滚 | 补偿撤销与清理全部成功 | 移除代次，插件可再次启动 |
| 可服务但带故障 | 贡献已完整恢复，但 PF4J 仍 `FAILED` | 保持服务，允许重试停止 |
| 必须前向修复 | 已提交数据库迁移，或恢复不完整 | 保留失败代次，禁止卸载 |

第二类是这套设计最反直觉的部分：**`FAILED` 不等于不可用**。原因见 [ADR-0006](../adr/0006-failed-is-not-unserviceable.md)。

## 2. 主矩阵

| # | 失败点 | 系统状态 | 对外可用性 | 允许的下一步 | 禁止 |
| ---: | --- | --- | --- | --- | --- |
| 1 | `apply()` 中途抛异常，补偿成功 | `FAILED` → 代次移除 | 不可用，无残留 | 重新启动 | 卸载（正常路径） |
| 2 | `activate()` 中途抛异常，补偿成功 | 同上 | 同上 | 重新启动 | 同上 |
| 3 | 启动补偿中 `revoke()` 或 `completeRevoke()` 失败 | `FAILED` + 保留上下文与句柄 | 不可用 | **重试停止** | 卸载、启动 |
| 4 | 启动时迁移已提交 | `PluginMigrationCommittedException` | 不可用 | 前向修复后发布新版本 | 回滚旧 JAR |
| 5 | 停止时 REST 排空超时 | `FAILED`，贡献已恢复 | **可用** | 重试停止 | 卸载 |
| 6 | 停止时事件/任务/扩展排空超时 | 同 #5 | **可用** | 重试停止 | 卸载 |
| 7 | 停止时某贡献 `revoke()` 失败，其余恢复成功 | `FAILED`，贡献已恢复 | **可用** | 重试停止 | 卸载 |
| 8 | 停止时恢复不完整 | `FAILED` + `restorationFailed` | **不可用** | 重试停止 | 卸载 |
| 9 | `completeRevoke()` 部分成功 | `FAILED`，部分条目 `COMPLETED` | **不可用** | 重试停止 | 卸载 |
| 10 | `context.close()` 失败 | `FAILED`，上下文保留 | 不可用 | 重试停止 | 卸载 |
| 11 | 升级中新版本迁移已提交 | 新版本 `FAILED`，旧备份保留 | 不可用 | 修复并发布后续版本 | 自动回滚 |
| 12 | 升级中新版本启动失败但可卸载 | 回滚到旧版本 | 旧版本可用 | 重新升级 | — |
| 13 | 升级中卸载不完整 | 新旧归档并存，报告 `rollback aborted` | 不可用 | 停止/卸载入口重试清理 | 重建升级事务 |

## 3. 逐项说明

### 3.1 #1 #2 启动补偿成功

`compensateFailedStart` 完成两轮遍历后，若 `committed` 与 `restorationFailed` 均为假，执行 `generations.remove(pluginId, generation)` 并返回原异常。

状态：PF4J `FAILED`（或 `CREATED`），Spring 子上下文已关闭，无注册表残留。

处置：直接重新启动。归档已在磁盘上，不需要重新安装。

### 3.2 #3 启动补偿不完整

触发条件：补偿期间任一 `revoke()` 或 `completeRevoke()` 抛异常。

结果：

```java
retainedFailures.add(pluginId);
contexts.putIfAbsent(pluginId, context);   // 上下文保留
throw exception;                          // 抛给 PF4J，状态 FAILED
```

（`PluginSpringContexts.java:48-53`）

处置：修复根因后走**停止**路径，不是启动路径。停止会复用已有句柄继续补偿。

### 3.3 #4 迁移已提交

`PluginMigrationContributionHandler` 在 Flyway 执行阶段抛出的任何异常都被包装为 `PluginMigrationCommittedException`（见 [runtime-contributions.md](runtime-contributions.md#64-失败分类)）。

`compensateFailedStart` 中 `committed` 的判定优先于 `restorationFailed`：

```java
if (committed) return new PluginMigrationCommittedException(generation.pluginId, failure);
```

`PluginRuntime.startPlugin` 再沿 cause 链把它原样抛出，管理 API 得到可区分的错误。

处置：**不恢复旧代码**。旧代码面对已前进的数据库结构，可能写入不合规数据或读到不存在的列。正确动作是修复并发布后续版本，或执行经过验证的数据库恢复流程。

### 3.4 #5 #6 #7 停止失败但可恢复

这三项的共同点：某一步失败，`restoreTrackers` 把贡献和扩展准入都恢复回来。

```java
private void restoreTrackers(String pluginId, RuntimeException failure) {
    try {
        if (!contributionRegistry.isActive(pluginId)) {
            contributionRegistry.restore(pluginId);
        }
    } catch (RuntimeException restoreFailure) { failure.addSuppressed(restoreFailure); }
    if (!contributionRegistry.isActive(pluginId)) return;
    try {
        invocationTracker.restore(pluginId);
    } catch (RuntimeException restoreFailure) { failure.addSuppressed(restoreFailure); }
}
```

（`PluginSpringContexts.java:144-163`）

注意第二段：**扩展准入只在贡献真正恢复后才重开**。否则会出现"请求能进但一调扩展就失败"的窗口，表现为插件对请求返回 500。

恢复完成后的状态：`retainedFailures` 含该 ID、上下文 `isActive`、贡献 `isActive`、租约 `isActive` → `isRestored()` 为真 → 请求、扩展、事件、任务全部正常。

处置：诊断后重试停止。重试会跳过已 `PAUSED` / `COMPLETED` 的条目。

### 3.5 #8 恢复不完整

只要有一个条目的 `restore()` 抛异常，`generation.restorationFailed = true` 且 `paused` 保持为真。

后果链：

```text
contributionRegistry.isActive → false
    → restoreTrackers 的第二段 return，扩展准入不重开
    → isRestored() → false
    → invokeExtension 拒绝
    → readPluginAsset 拒绝
```

此时的插件是**真停机**：路由可能还在（因为 `completeRevoke` 未执行），但任何请求都会在扩展调用处失败。

处置：只能重试停止。这类失败通常意味着某个贡献的恢复逻辑有缺陷，需要修复插件或内核代码并重启进程。

### 3.6 #9 部分清理完成

`completeRevoke` 按逆序逐个执行，失败即中断。已完成的条目状态为 `COMPLETED`。

`isRestorable()` 因此返回 `false`：

```java
return generation.entries.stream().noneMatch(entry -> entry.state == State.COMPLETED);
```

`restore()` 直接抛：

```java
throw new PluginRevocationException(pluginId,
    new IllegalStateException("Contributions were already finalized and cannot be restored"));
```

（`PluginContributionRegistry.java:130-133`）

处置：同 #8，只能重试停止。**不可假装恢复**——某些资源已经永久释放。

### 3.7 #10 上下文关闭失败

`context.close()` 抛异常时：

```java
retainedFailures.add(pluginId);
throw new PluginRevocationException(pluginId, exception);
```

此时 `contexts` 表中仍有该上下文（移除语句在 `close()` 之后），`retainedFailures` 已加。`isRestored()` 会检查 `context.isActive()`——关闭失败的上下文通常已不 active，因此判定为不可服务。

处置：重试停止。第二次 `stop` 会再次尝试 `completeRevoke`（因为 `hasContributions` 仍为真）与 `close()`。

### 3.8 #11 升级中迁移已提交

`PluginManagementService.upgrade` 的失败分支：

```java
if (hasCause(exception, PluginMigrationCommittedException.class)) {
    auditLog.record(actor, "upgrade", pluginId, staged.version(),
                    "failed after migration committed or commit state unknown; forward fix required");
    throw new IllegalStateException(committed.getMessage(), exception);
}
```

代码在这里**直接返回，不进入回滚**。旧归档保留在 `.backups`，新归档留在插件目录，新版本处于 `FAILED`。

处置：人工介入。这与 #4 同源，只是发生在升级流程里。

### 3.9 #12 升级可回滚

回滚的前提条件（依次检查）：

1. 无 `PluginMigrationCommittedException`。
2. 无 `PluginRevocationException`。
3. `pluginRuntime.unloadPlugin(pluginId)` 返回 `true` **且** `pluginRuntime.plugin(pluginId)` 不再存在。

三项全部满足才执行：

```java
if (newMoved) Files.deleteIfExists(destination);
if (oldMoved) { move(backup, oldArchive); pluginRuntime.installPlugin(oldArchive); }
```

第 3 项的双重检查是必要的：`unloadPlugin` 返回 `true` 不保证插件已从注册表消失（PF4J 的依赖解析可能保留包装器）。

### 3.10 #13 回滚中止

回滚中止时的报告消息是固定文案：

```text
Plugin upgrade rollback aborted; new version remains loaded/failed: {pluginId}
```

状态：新归档在插件目录，旧归档在 `.backups`，插件 `FAILED`。

处置：解除故障后用现有的停止/卸载入口重试清理。**只有成功卸载才删除新归档**，旧备份保留供人工恢复。

不需要重建成升级事务——升级流程本身没有事务表，它是文件操作 + PF4J 状态操作的组合。

## 4. 异常类型速查

| 异常 | 抛出位置 | 含义 | 处置方向 |
| --- | --- | --- | --- |
| `PluginRevocationException` | 注册表、`PluginSpringContexts` | 撤销或恢复未完成，存在残留 | 重试停止 |
| `PluginMigrationCommittedException` | 迁移处理器、注册表 | 数据库已前进或状态未知 | 前向修复 |
| `IllegalStateException`（各种消息） | 各处 | 具体业务错误，看消息 | 读日志 |

`PluginRuntime.startPlugin` 的异常映射只识别前两种和一条特定消息：

```java
if (current.getMessage() != null && current.getMessage().contains("Timed out waiting for extension")) {
    throw new IllegalStateException(current.getMessage(), failure);
}
```

（`PluginRuntime.java:111-113`）

这条消息匹配是字符串耦合，属于实现脆弱点：修改 `PluginInvocationTracker` 的超时消息会让这个分支失效。

## 5. 失败注入测试覆盖

现有测试与对应矩阵项：

| 测试 | 覆盖项 |
| --- | --- |
| `PluginGreetingRecoveryHttpTest` | #5（REST 排空超时后继续服务、重试停止成功） |
| `PluginRuntimeExtensionDrainTest` | #6（扩展排空超时后重新发现并调用） |
| `PluginRuntimeRevocationTest` | #1 #2 #3 #8 #9（恢复、同代次重试、补偿清理失败保留） |
| `PluginStopOrderingTest` | 阶段顺序：排空期间扩展调用仍可进入 |
| `PluginInvocationTrackerConcurrencyTest` | 租约计数在并发获取/释放下不失平 |
| `PluginRuntimeSnapshotTest` | 排空期间读快照不阻塞，且不遍历 PF4J 可变注册表 |
| `PluginRequestTrackerAsyncTest` | 异步请求只扣减一次、旧请求通知不影响新代次 |
| `PluginRestContributionHandlerTest` | #5（REST 超时恢复与重试撤销） |
| `PluginMvcConfigurationTest` | 跟踪器只作用于插件路由 |
| `PluginErrorSemanticsTest` | 插件端点错误降级（见 [runtime-contributions.md](runtime-contributions.md#26-错误降级语义)） |
| `PlatformEventBusRevocationTest` | #6（事件暂停超时后恢复） |
| `PluginJobSchedulerRevocationTest` | #6（任务暂停超时后恢复） |
| `PluginManagementServiceUpgradeTest` | #11 #12 #13 |
| `PluginMigrationContributionHandlerTest` | #4（保守前向修复分类） |

未覆盖：**每个贡献阶段的逐阶段注入失败**（Backlog P0 明确要求）。当前测试集中在"超时"和"恢复失败"两类，缺少"第 N 个处理器 `apply` 失败时前 N-1 个是否全部撤销"的系统化验证。

## 6. 判断流程

故障现场可用这个流程快速定位：

```text
1. PF4J 状态是什么？
   ├─ STARTED  → 正常，问题不在插件生命周期
   ├─ DISABLED / STOPPED → 已停机，检查是否应启动
   └─ FAILED  → 继续

2. 插件还能服务吗？（看日志是否有 503、扩展调用是否报 "not accepting"）
   ├─ 能服务 → #5 #6 #7 类，诊断根因后重试停止
   └─ 不能服务 → 继续

3. 有数据库迁移吗？（审计日志搜 "forward fix required"）
   ├─ 有 → #4 #11 类，前向修复
   └─ 无 → #3 #8 #9 #10 类，重试停止

4. 重试停止还失败？
   → 保留现场：收集日志、PF4J failedException、贡献注册表状态
   → 这属于需要修复代码的缺陷，不是运维可绕过的状态
```