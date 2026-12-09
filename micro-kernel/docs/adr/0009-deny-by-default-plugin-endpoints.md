# 插件端点默认拒绝，必须显式声明访问策略

Status: accepted

## 背景

插件的 REST 路由注册到宿主 MVC，共享宿主的全局安全链。全局链对 `/api/plugins/**` 是放行的（`anyRequest().permitAll()`），因为宿主的认证体系不知道有哪些插件、每个端点需要什么权限。

这意味着**如果没有额外机制，所有插件端点都会公开**——默认开放是最危险的默认值。

## 决策

每个插件映射方法**必须且只能**声明一种访问策略，注册阶段强制校验：

```java
boolean permissionProtected = AnnotatedElementUtils.findMergedAnnotation(method, RequiresPermission.class) != null;
boolean publicEndpoint = AnnotatedElementUtils.findMergedAnnotation(method, PublicEndpoint.class) != null;
if (permissionProtected == publicEndpoint) {
    throw new IllegalStateException("Plugin endpoint must declare exactly one access policy: "
        + handlerType.getName() + "#" + method.getName());
}
```

（`PluginRequestMappingHandlerMapping.java:55-59`）

条件 `permissionProtected == publicEndpoint` 同时捕获两种违规：

| `@RequiresPermission` | `@PublicEndpoint` | `==` 结果 | 判定 |
| --- | --- | --- | --- |
| 有 | 无 | `true != false` → false | 通过，受保护 |
| 无 | 有 | `false != true` → false | 通过，公开 |
| 无 | 无 | `false == false` → true | **违规**：缺少策略 |
| 有 | 有 | `true == true` → true | **违规**：策略冲突 |

**校验发生在注册阶段**，因此违规插件启动失败，不会出现"路由已注册但策略未定"的窗口。

运行时判定由 `PluginRequestTracker.authorizationFailure` 执行，五道检查：

```text
1. 有 @PublicEndpoint          → 放行
2. 无 @RequiresPermission      → 拒绝（Missing endpoint access policy）
3. 权限未被本插件声明           → 拒绝（Undeclared endpoint permission）
4. 未认证或匿名                 → 拒绝（Unauthenticated）
5. authorities 不含所需权限     → 拒绝（Permission denied）
```

（`PluginRequestTracker.java:106-130`）

第 3 项是重要的二次校验：即使注册阶段通过，插件仍可能在运行时修改声明。这个检查保证"要求一个从未声明的权限"不会被当作通过。

## 否决的备选

**默认公开**：即不检查、不声明就是公开。这是最差的选择——插件作者忘记加注解时不会报错，端点静默暴露。

**默认受保护（无注解即要求认证）**：比默认公开安全，但"要求什么权限"无法确定。若退化为"仅要求已认证"，会出现"任何登录用户都能访问任何插件端点"的横向越权。

**在全局 `SecurityFilterChain` 中按路径配置**：宿主的过滤链在启动时固定，而插件在运行期动态注册路由。无法为未知路径预先配置授权规则。

**要求插件自己注册 `SecurityFilterChain`**：会绕过宿主的认证与统一处理，且多链匹配顺序难以推理。已明确列为非目标。

**只用一个注解，缺省值代表公开**：`@RequiresPermission` 缺省值为公开，则忘记写注解等于公开；缺省值为受保护则无法表达"需要什么权限"。

## 后果

**收益**

- 端点默认不公开，忘记声明会导致启动失败而不是静默暴露。
- 策略冲突在启动时暴露，不会出现"两个注解叠加后行为不确定"。
- 权限必须由插件声明，防止"要求一个不存在的权限"被误当作严格。

**代价**

- **所有插件映射方法都必须加注解**，包括示例里的每个方法。忘记加注解的开发体验是"插件启动失败"，错误消息指向具体方法（`Class#method`），可定位。
- host 侧无法为插件端点配置细粒度策略（如方法级、参数级），只能靠插件声明。
- 未认证访问受保护端点返回 `403` 而非 `401`。因为判定在 `PluginRequestTracker` 中执行，它只做 authorization，不发起 authentication challenge。
- `@RequiresPermission` 的权限点必须由插件自己的 `PluginPermissionProvider` 声明，`isDeclared` 才会通过。这要求权限声明与端点声明保持同步，没有编译期检查。

## 与全局安全链的关系

```text
全局链:  /api/plugins/** → 放行（permitAll）
                ↓
端点级:  PluginRequestTracker 判定（本 ADR）
```

"全局放行"不等于"端点公开"。这个分层是必要的：全局链负责粗粒度区域（管理 API、Actuator），端点级负责插件自己的授权模型。

`PluginRequestTracker` 只对插件路由生效：

```java
registry.addInterceptor(requestTracker).addPathPatterns("/api/plugins/**");
```

（`PluginMvcConfiguration.java`）宿主自己的请求完全不进入插件权限查询。

## 重新评估条件

- 需要端点级之外的授权（如按数据归属、按租户）：当前只有"持有某个权限"这一种模型。
- 插件数量增长到权限声明难以管理：可能需要权限命名规范或集中注册表。
- 需要区分 `401` 与 `403`：需要在跟踪器之前插入认证入口，或改为在 `SecurityFilterChain` 中处理插件前缀。

## 相关

- 实现：`kernel-app/.../PluginRequestMappingHandlerMapping.java`、`kernel-app/.../PluginRequestTracker.java`、`kernel-api/.../PublicEndpoint.java`、`kernel-api/.../RequiresPermission.java`
- 设计：[runtime-contributions.md](../design/runtime-contributions.md#2-rest-端点)、[security-observability.md](../design/security-observability.md#12-anyrequestpermitall-的真实含义)
- 测试：`PluginGreetingHttpTest`（管理鉴权与权限矩阵）