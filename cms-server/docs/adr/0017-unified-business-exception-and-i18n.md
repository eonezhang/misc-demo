# 统一业务异常体系、全局异常处理与参数校验国际化

Status: accepted

各业务模块原先各自维护独立异常子类型（总计 37 个异常类）与局部 `@RestControllerAdvice`（10 个模块级 Advice），并把大量输入校验手写在控制器与独立校验类里。随着功能模块增多，这种做法带来三类问题：

- **异常类型膨胀与重复映射代码**：每个业务错误都要新增异常子类与 `switch` 分支；
- **校验入口分散**：控制器缺少统一的 Bean Validation 声明，难以利用标准校验框架并结合 OpenAPI 与消息国际化；
- **多语言文案缺失**：`ProblemDetail` 的 `title` 与 `detail` 为硬编码英文或零散文本，无法随 `Accept-Language` 自动切换且默认中文。

## Considered Options

- **继续为每个业务语义维护独立 `Exception` 子类 + 局部 Advice**：被否，类型爆炸且各模块响应格式与国际化容易漂移。
- **使用单一 `BusinessException` + `ErrorCode` 接口 + 全局 `GlobalExceptionHandler` + Bean Validation**：采纳，将错误语义收敛到各模块纯 Java 的 `ErrorCode` 枚举（不依赖任何框架），由全局唯一处理器统一输出兼容 RFC 7807 的本地化 `ProblemDetail`。

## Consequences

- **统一异常与错误码契约**：`common.error.ErrorCode` 定义 `code()`、`httpStatus()`、`messageArgNames()` 与 `messageKey()`；`common.error.BusinessException` 为唯一业务运行时异常，利用 Java 25 灵活构造器（JEP 513）在进入 `super(...)` 前校验参数个数并绑定错误码、HTTP 状态码与国际化占位参数，同时通过静态工厂（`withStatus`、`withCause`、`invalidField`、`invalidFields`）避免构造器重载歧义。
- **全库单一全局异常处理器**：`common.interfaces.GlobalExceptionHandler`（继承 `ResponseEntityExceptionHandler`）为唯一的 `@RestControllerAdvice`，与过滤器层共享 `ProblemDetailFactory` 和 `ProblemResponseWriter`（显式按 `LocaleResolver` 解析并采用 UTF-8 输出，避免 Servlet 默认 `ISO-8859-1` 或 JVM 默认 Locale 污染）。所有模块级异常类与局部 Advice 已清除。
- **兼容性与本地化策略**：HTTP 状态码、`code`、`errors`（`[{"field","code"}]`）与领域扩展属性（如 `currentVersion`、`updatedBy`、`key`、`maxSizeBytes` 等）完全保持不变；新增 `errorMessages` 映射（`field -> 本地化文案`），`title` / `detail` 按 `Accept-Language` 解析，默认简体中文（`zh_CN`），支持英文（`en`），且 `validation.*` 验证错误与 `error.*` 错误码均由 `ErrorCodeCatalogTest` 启动校验完备性。
- **控制器输入验证闭环**：所有请求体（`@RequestBody`）与查询参数对象（`@ParameterObject`）均启用 `@Valid` 与 Jakarta Bean Validation 注解；控制器方法通过 `@InvalidRequestCode` 声明对应的 `INVALID_*` 请求错误码，并由启动校验器 `InvalidRequestCodeValidator` 强制保证无遗漏、无拼写错误。
