package cn.tripcrm.cms.server.common.error;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 统一业务异常：所有业务规则失败、状态冲突、资源不存在与校验拒绝均通过 {@link ErrorCode} 标记，
 * 不必再为不同业务场景派生新的异常子类。
 */
public class BusinessException extends RuntimeException {

	private final ErrorCode errorCode;
	private final int httpStatus;
	private final Object[] messageArgs;
	private final List<FieldViolation> fieldViolations;
	private final Map<String, Object> extraProperties;

	public BusinessException(ErrorCode errorCode, Object... messageArgs) {
		this(errorCode, Objects.requireNonNull(errorCode, "errorCode").httpStatus(), null,
				messageArgs, List.of(), Map.of());
	}

	public static BusinessException withStatus(ErrorCode errorCode, int httpStatus, Object... messageArgs) {
		return new BusinessException(errorCode, httpStatus, null, messageArgs, List.of(), Map.of());
	}

	public static BusinessException withCause(ErrorCode errorCode, Throwable cause, Object... messageArgs) {
		return new BusinessException(errorCode, Objects.requireNonNull(errorCode, "errorCode").httpStatus(),
				cause, messageArgs, List.of(), Map.of());
	}

	private BusinessException(ErrorCode errorCode, int httpStatus, Throwable cause,
			Object[] messageArgs, List<FieldViolation> fieldViolations,
			Map<String, Object> extraProperties) {
		Objects.requireNonNull(errorCode, "errorCode");
		if (httpStatus < 100 || httpStatus > 599) {
			throw new IllegalArgumentException("Invalid HTTP status: " + httpStatus);
		}
		Object[] normalizedArgs = messageArgs == null ? new Object[0] : messageArgs.clone();
		int expectedArgs = errorCode.messageArgNames().size();
		if (normalizedArgs.length != expectedArgs) {
			throw new IllegalArgumentException(
					"ErrorCode " + errorCode.code() + " expects " + expectedArgs
							+ " message args " + errorCode.messageArgNames()
							+ ", got " + normalizedArgs.length);
		}
		List<FieldViolation> copiedViolations = fieldViolations == null ? List.of() : List.copyOf(fieldViolations);
		Map<String, Object> copiedProps = extraProperties == null || extraProperties.isEmpty()
				? Map.of()
				: Collections.unmodifiableMap(new LinkedHashMap<>(extraProperties));
		super(buildDiagnosticMessage(errorCode, normalizedArgs, copiedViolations), cause);
		this.errorCode = errorCode;
		this.httpStatus = httpStatus;
		this.messageArgs = normalizedArgs;
		this.fieldViolations = copiedViolations;
		this.extraProperties = copiedProps;
	}

	public static BusinessException invalidField(ErrorCode errorCode, String field, String ruleCode,
			Object... fieldArgs) {
		return invalidFields(errorCode, List.of(new FieldViolation(field, ruleCode, fieldArgs)));
	}

	public static BusinessException invalidFields(ErrorCode errorCode, List<FieldViolation> violations) {
		if (violations == null || violations.isEmpty()) {
			throw new IllegalArgumentException("field violations must not be empty");
		}
		return new BusinessException(errorCode, Objects.requireNonNull(errorCode, "errorCode").httpStatus(),
				null, new Object[0], violations, Map.of());
	}

	public ErrorCode errorCode() {
		return errorCode;
	}

	public int httpStatus() {
		return httpStatus;
	}

	public Object[] messageArgs() {
		return messageArgs.clone();
	}

	public List<FieldViolation> fieldViolations() {
		return fieldViolations;
	}

	public Map<String, Object> extraProperties() {
		return extraProperties;
	}

	public boolean is(ErrorCode candidate) {
		return candidate != null && errorCode.code().equals(candidate.code());
	}

	public Object arg(String argName) {
		int index = errorCode.messageArgNames().indexOf(argName);
		if (index < 0 || index >= messageArgs.length) {
			return null;
		}
		return messageArgs[index];
	}

	public BusinessException withArg(String argName, Object newValue) {
		int index = errorCode.messageArgNames().indexOf(argName);
		if (index < 0) {
			throw new IllegalArgumentException(
					"ErrorCode " + errorCode.code() + " does not declare arg '" + argName + "'");
		}
		Object[] updated = messageArgs.clone();
		updated[index] = newValue;
		return new BusinessException(errorCode, httpStatus, this, updated, fieldViolations, extraProperties);
	}

	public BusinessException withProperty(String key, Object value) {
		Objects.requireNonNull(key, "key");
		Map<String, Object> updated = new LinkedHashMap<>(extraProperties);
		if (value == null) {
			updated.remove(key);
		} else {
			updated.put(key, value);
		}
		return new BusinessException(errorCode, httpStatus, this, messageArgs, fieldViolations, updated);
	}

	private static String buildDiagnosticMessage(ErrorCode errorCode, Object[] args,
			List<FieldViolation> violations) {
		if (!violations.isEmpty()) {
			return errorCode.code() + " " + violations;
		}
		if (args.length == 0) {
			return errorCode.code();
		}
		return errorCode.code() + " " + Arrays.toString(args);
	}

	/** 字段级校验违规：规则码用于 {@code errors}，消息键 {@code validation.<ruleCode>} 用于本地化。 */
	public record FieldViolation(String field, String ruleCode, List<Object> messageArgs,
			String preResolvedMessage) {

		public FieldViolation {
			Objects.requireNonNull(field, "field");
			Objects.requireNonNull(ruleCode, "ruleCode");
			messageArgs = messageArgs == null
					? List.of()
					: Collections.unmodifiableList(new ArrayList<>(messageArgs));
		}

		public FieldViolation(String field, String ruleCode, Object... args) {
			this(field, ruleCode, args == null ? List.of() : Arrays.asList(args), null);
		}

		public static FieldViolation preResolved(String field, String ruleCode, String localizedMessage) {
			return new FieldViolation(field, ruleCode, List.of(), localizedMessage);
		}

		public String messageKey() {
			return "validation." + ruleCode;
		}

		public Object[] messageArgsArray() {
			return messageArgs.toArray();
		}
	}
}
