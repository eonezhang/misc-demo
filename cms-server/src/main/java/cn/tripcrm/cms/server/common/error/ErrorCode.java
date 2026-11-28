package cn.tripcrm.cms.server.common.error;

import java.util.List;

/**
 * 统一业务错误编码接口（纯 Java，无框架依赖）。
 *
 * <p>每个错误编码声明机器可读码、默认 HTTP 响应码，以及用于国际化消息和
 * {@code ProblemDetail} 扩展属性的有序参数名列表。
 */
public interface ErrorCode {

	/** 机器可读错误码（写入 problem+json 的 {@code code} 字段），对外契约，永不改名。 */
	String code();

	/** 默认 HTTP 响应码。 */
	int httpStatus();

	/**
	 * 国际化消息占位符 {@code {0}, {1}, ...} 对应的参数名列表；
	 * 同时作为非 null 扩展字段名写入 ProblemDetail。
	 */
	default List<String> messageArgNames() {
		return List.of();
	}

	/** 国际化消息键前缀：{@code error.<CODE>}（配套 {@code .title} 与 {@code .detail}）。 */
	default String messageKey() {
		return "error." + code();
	}
}
