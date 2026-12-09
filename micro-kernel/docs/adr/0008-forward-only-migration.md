# 数据库迁移只向前，不自动降级

Status: accepted

## 背景

插件升级失败时需要回滚。代码回滚是可行的（保留旧归档、卸载新插件、重新加载旧版本）。但数据库不是：Flyway 迁移执行后，`flyway_schema_history` 已记录，表结构已改变。

问题：**代码回滚时数据库要不要跟着回滚？**

## 决策

**不回滚数据库。已提交迁移后的失败一律进入前向修复路径。**

具体实现分两层：

### 第一层：分类

`PluginMigrationContributionHandler` 把 Flyway 执行阶段的**任何**运行时异常都归类为"已提交或提交状态未知"：

```java
try {
    migrationsExecuted = flyway.migrate().migrationsExecuted;
} catch (RuntimeException exception) {
    throw new PluginMigrationCommittedException(pluginId, exception);
}
```

### 第二层：传播

`PluginMigrationCommittedException` 在整条链上享有最高优先级：

| 位置 | 行为 |
| --- | --- |
| `compensateFailedStart` | `committed` 判定优先于 `restorationFailed` |
| `PluginRuntime.startPlugin` | 沿 cause 链优先抛出此异常 |
| `PluginManagementService.upgrade` | 检测到即跳过回滚，审计记录 `forward fix required` |

### 第三层：阻止降级

`PluginContribution.hasCommittedChanges()` 在迁移处理器上恒为 `true`：

```java
return new PluginContribution() {
    @Override
    public boolean hasCommittedChanges() { return true; }
    @Override
    public void revoke() { }   // 不操作数据库
};
```

注册表在任何补偿或撤销路径中只要发现此标记，就不再走"可完全回滚"的分支。

## 否决的备选

**用 Flyway 的 `undo` 或 `clean` 自动降级**：
- `undo` 需要为每个迁移写回滚脚本，是额外且易错的维护负担，且 Flyway 社区版不提供。
- `clean` 会删除整个 schema，等价于丢数据。
- 即使有正确回滚脚本，降级窗口内的数据变更（新版本写入的新格式记录）也无法回滚。回滚表结构后旧代码会读到无法解析的数据。

**回滚旧代码，保留新数据库结构**：
- 这正是要避免的情况。旧代码面对已前进的结构，可能读到不存在的列、写入缺失的必填列，或在无感知的情况下产生不一致数据。
- 更隐蔽的风险：旧代码可能"恰好能跑"，于是没人发现问题，直到数据损坏暴露。

**记录"迁移前的 schema 快照"用于恢复**：
- 需要每个迁移前做完整备份，成本与数据库规模成正比。
- 恢复会丢失迁移后的所有数据写入，不是真正的回滚。

**让插件自己决定能否降级**：
- 把最危险的判断交给最容易出错的代码。当前设计刻意让迁移处理器"无权决定"，只要执行过就视为不可逆。

## 后果

**收益**

- 不会出现旧代码面对新结构的静默数据损坏。
- 失败语义明确：`PluginMigrationCommittedException` 一出现，运维就知道该走人工流程，不会再尝试自动回滚。
- 与"迁移在贡献顺序最前（order 10）"配合：数据结构先就绪，后续子系统失败时数据库状态是确定的。

**代价**

- **升级失败可能无法自动恢复**。这是一次真实的可用性损失：新版本启动失败且迁移已提交时，插件停在新版本 `FAILED`，必须发布后续版本修复。
- 保守分类会误伤：Flyway 在**未实际执行任何 SQL** 的情况下抛异常（如连接被拒、锁超时）也会被归为 committed。这类情况下本可以安全回滚，但系统选择要求人工确认。
- 需要配套的运维流程。没有流程时，这类失败会变成"卡住的插件"，见 [operations.md](../operations.md)。
- `hasCommittedChanges()` 是人工标记，不是从数据库真实状态推导。如果未来新增一个产生不可逆副作用的贡献类型却忘记标记，会产生错误的"可回滚"判定。

## 保守分类的正确性

```text
Flyway 调用前 → 位置格式、插件 ID、DataSource 全部校验通过 → 失败可安全回滚
Flyway 调用中 → 可能已执行部分 SQL，可能已提交，可能连接中断未知
Flyway 调用后 → 明确已提交
```

只有"调用前"这一段的失败可以证明数据库未变。一旦进入 `flyway.migrate()`，就无法在不读库的情况下证明未提交。选择保守分类是正确的：**误判"已提交"的代价是多余的人工介入，误判"未提交"的代价是数据损坏。**

## 重新评估条件

- 数据库不是关系型或支持事务性 DDL（如部分数据库的 DDL 可回滚）：分类可以更精确，允许真正的自动回滚。
- 引入版本化 API 或事件源等"向后兼容"架构，使旧代码能安全读取新结构：`hasCommittedChanges` 的含义需要重新定义。
- 拥有成熟的 schema 快照与恢复能力：可以考虑"恢复到迁移前快照"作为受控的人工选项（不是自动流程）。

## 相关

- 实现：`kernel-core/.../PluginMigrationContributionHandler.java`、`kernel-core/.../PluginMigrationCommittedException.java`、`kernel-app/.../PluginManagementService.java`
- 设计：[runtime-contributions.md](../design/runtime-contributions.md#6-数据库迁移)、[failure-recovery.md](../design/failure-recovery.md#33-4-迁移已提交)
- 测试：`PluginManagementServiceUpgradeTest`、`PluginMigrationContributionHandlerTest`