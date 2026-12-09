# 插件数据库 schema 由 SHA-256 派生

Status: accepted

## 背景

每个插件需要独立的数据库 schema，实现数据所有权隔离：插件的表、`flyway_schema_history` 都只在它自己的 schema 内。

schema 名需要满足：

1. 由 `pluginId` 确定性派生（重启后能找回）。
2. 是合法的 Postgres 标识符。
3. 不同 `pluginId` 之间不冲突。
4. 长度在标识符上限内。

## 决策

```java
public static String schemaName(String pluginId) {
    byte[] digest = MessageDigest.getInstance("SHA-256").digest(pluginId.getBytes(UTF_8));
    return "plg_" + HexFormat.of().formatHex(digest, 0, 20);
}
```

（`PluginMigrationContributionHandler.java:82-89`）

结果形如 `plg_` + 40 位十六进制，共 44 字符。

插件通过 `platform.plugin.schema` 属性拿到这个名字，不需要自己计算。

## 为什么不用插件 ID 本身

| 问题 | 直接用 `pluginId` 的后果 |
| --- | --- |
| 大小写 | Postgres 未加引号的标识符折叠为小写，`Orders` 与 `orders` 映射到同一 schema |
| 特殊字符 | `-`、`.` 需加引号，拼接时容易注入或语法错误 |
| 长度 | Postgres 标识符上限 63 字节，长 ID 会被截断，截断后可能冲突 |
| 前缀冲突 | 插件 ID `platform` 与内核的 `platform` schema 冲突 |

加哈希前缀 `plg_` 还有一个作用：**让插件 schema 与内核 schema（`platform`）在视觉上明显区分**，避免运维误操作。

## 否决的备选

**`plg_` + 归一化的 pluginId**（如全小写、特殊字符替换为下划线）：仍然需要处理截断，且归一化会制造新的冲突（`orders-api` 与 `orders_api` 归一化后同名）。`kernel-core` 的测试目录里恰好有 `orders-api` 和 `orders_api` 两组迁移，就是为了防这个。

**`plg_` + UUID v5（基于 pluginId）**：可行，但 UUID 需要额外库或手写实现，SHA-256 在 JDK 里现成。

**`plg_` + 完整 SHA-256（64 字符）**：总长 68，超过 63 字节上限。

**不使用独立 schema，用表名前缀隔离**：无法隔离 `flyway_schema_history`，且没有任何强制手段阻止插件跨插件查询。

## 后果

**收益**

- 确定性：同一 `pluginId` 永远得到同一 schema，重启不需要额外元数据。
- 无冲突：40 位十六进制，碰撞概率可忽略；`orders-api` 与 `orders_api` 得到不同 schema。
- 合法性：全十六进制加固定前缀，无需引号，任意数据库兼容。
- 长度安全：44 字符远低于上限。

**代价**

- **schema 名不可读**。运维看到一个 `plg_a3f9...` 无法判断属于哪个插件。这是实际运维负担：排查问题时必须在插件 ID 与 schema 名之间做映射。
  - 缓解方式：当前无自动化映射表。可以从插件目录的 JAR manifest 读出 `Plugin-Id` 并计算，但没有现成工具。
- 改变派生规则等于改变 schema 名。任何调整（如换哈希算法、改字节数）都会让已有插件的 schema 变成"孤儿"，旧数据无法被新代码找到。规则一旦有生产数据就不可变更。
- schema 名无法人为指定。某些场景（如把插件数据迁移到指定 schema、与外部系统共用 schema）做不到。

## 重新评估条件

- 需要人工可读的 schema 名：应改为持久化映射表（而非确定性派生），代价是重启需读表且表本身要可靠。
- 数据迁移工具需要在插件 schema 间搬运数据：当前无工具支持，需要先有人工可识别的映射。
- 数据库不是 Postgres：标识符规则与大小写语义不同，需要重新验证 `plg_` 前缀与十六进制的兼容性。

## 相关

- 实现：`kernel-core/.../PluginMigrationContributionHandler.java`（`schemaName` 静态方法）
- 测试：`kernel-core/src/test/resources/db/migration-test/` 下的 `orders-api` 与 `orders_api` 目录
- 设计：[runtime-contributions.md](../design/runtime-contributions.md#62-schema-命名)