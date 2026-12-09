# 内核优先类加载，平台依赖声明为 compileOnly

Status: accepted（类加载策略尚未在代码中显式化）

## 背景

插件拥有独立 `PluginClassLoader`。如果插件归档里自带 Spring、PF4J 或 `kernel-api` 的副本，同一个类会被两个类加载器各加载一次，产生两类灾难性错误：

- `ClassCastException`：`instanceof` 与强转失败，即使两边的类名与字节码完全一致。
- `LinkageError` / `NoSuchMethodError`：一方用新版本、一方用旧版本。

这类错误的位置与根因距离很远，往往在插件运行数分钟后才暴露。

## 决策

采用**内核优先**的类加载语义：`kernel-api`、PF4J、Spring、Jakarta、日志 API、Jackson 等共享类型一律由内核类加载器提供。

插件工程通过两条机制保证自己的归档不含这些类型：

1. **`compileOnly` 依赖**：convention plugin 自动添加 `kernel-api` 与 Spring Boot BOM 为 `compileOnly`，插件工程也只以 `compileOnly` 声明 Spring 模块。
2. **归档检查**：`jar` 任务 `doLast` 中扫描归档条目，若包含 `org/springframework/`、`org/pf4j/`、`dev/microkernel/api/` 下的类则构建失败。

```kotlin
val invalidEntry = archive.entries().asSequence().firstOrNull { entry ->
    !entry.isDirectory && (entry.name.startsWith("org/springframework/") ||
        entry.name.startsWith("org/pf4j/") || entry.name.startsWith("dev/microkernel/api/"))
}
check(invalidEntry == null) { "Plugin archive must not bundle platform APIs: ${invalidEntry?.name}" }
```

## 否决的备选

**每个插件自带全部依赖（fat jar）**：彻底隔离，但 `kernel-api` 类型必然出现两份，扩展接口无法跨类加载器传递。除非放弃扩展机制（改为进程间通信），否则不可行。

**`provided` + 运行期靠 Class-Path 引用**：与 `compileOnly` 等价，但更容易被误配成普通依赖。`compileOnly` 语义更明确，且 Gradle 会在编译期就报缺失。

**仅靠命名约定，不做构建检查**：一旦有人把 Spring 写成 `implementation`，问题只在运行期以 `ClassCastException` 出现。构建期失败的成本远低于运行期。

## 后果

**收益**

- 共享类型在 JVM 内只有一份，`kernel-api` 接口可以跨类加载器传递。
- 构建期拦截最常见的配置错误。
- 插件归档体积小。

**代价与当前缺陷**

- 检查只覆盖**三个包前缀**。Jakarta（`jakarta/`）、日志（`org/slf4j/`、`ch/qos/logback/`）、Jackson（`com/fasterxml/`）以及嵌套在第三方依赖里的 Spring 副本都不在检查范围内。
- **`PlatformPluginManager` 没有覆写类加载策略**，依赖 `DefaultPluginManager` 默认行为。"内核优先"目前是由"归档里没有重复类"间接实现的，不是由类加载器策略强制的。
- 如果插件私有依赖传递引入 Spring 核心包，构建检查会发现；但如果是 `org.springframework.boot` 之外的间接引用（如某库 shade 了部分类），可能漏检。

## 当前的实际保证链

```text
compileOnly 声明  →  防止编译期把平台库打进归档
归档检查          →  捕获三个前缀的违规（构建期）
bootJar 外置插件测试 →  捕获类加载冲突（集成测试期）
```

缺一环：**运行期类加载策略**。补上这一环需要覆写 `DefaultPluginManager` 的类加载行为，让共享包名优先走父加载器。Backlog P0 已列此项。

## 重新评估条件

- 覆写类加载策略后，本 ADR 应从"约定 + 检查"升级为"运行期强制"，状态改为 accepted 并去掉"策略尚未显式化"。
- 插件开始需要私有版本的 Spring（例如某插件依赖 Spring 6 新特性而内核在 5）：这在当前语义下无解，必须重新设计隔离边界或强制版本一致。

## 相关

- 实现：`build-logic/.../MicroKernelPluginPlugin.kt`、`plugins/sample-greeting-plugin/build.gradle.kts`
- 设计：[architecture.md](../design/architecture.md#3-类加载与依赖边界)