package cn.tripcrm.cms.server.common.interfaces;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.ErrorCode;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 统一的 {@code application/problem+json} 响应构造器：
 * MVC 全局异常处理与安全过滤器共用，保证同一套错误码、扩展属性与本地化规则。
 */
@Component
public class ProblemDetailFactory {

	private final MessageSource messages;

	public ProblemDetailFactory(MessageSource messages) {
		this.messages = messages;
	}

	public ProblemDetail from(BusinessException ex, Locale locale) {
		return build(ex.errorCode(), ex.httpStatus(), ex.messageArgs(),
				ex.fieldViolations(), ex.extraProperties(), locale);
	}

	public ProblemDetail problem(ErrorCode code, Locale locale, Object... args) {
		return build(code, code.httpStatus(), args, List.of(), Map.of(), locale);
	}

	public ProblemDetail validationProblem(ErrorCode topCode, List<BusinessException.FieldViolation> violations,
			Locale locale) {
		return build(topCode, topCode.httpStatus(), new Object[0], violations, Map.of(), locale);
	}

	public ResponseEntity<ProblemDetail> response(ProblemDetail problem) {
		return ResponseEntity.status(problem.getStatus())
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(problem);
	}

	public ResponseEntity<Object> objectResponse(ProblemDetail problem) {
		return ResponseEntity.status(problem.getStatus())
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(problem);
	}

	private ProblemDetail build(ErrorCode errorCode, int httpStatus, Object[] args,
			List<BusinessException.FieldViolation> violations, Map<String, Object> extraProperties,
			Locale locale) {
		Object[] safeArgs = args == null ? new Object[0] : args;
		String title = messages.getMessage(errorCode.messageKey() + ".title", safeArgs,
				errorCode.code(), locale);

		Map<String, String> errors = new LinkedHashMap<>();
		Map<String, String> errorMessages = new LinkedHashMap<>();
		String detail;
		if (violations != null && !violations.isEmpty()) {
			for (BusinessException.FieldViolation violation : violations) {
				String localized = violation.preResolvedMessage() != null
						? violation.preResolvedMessage()
						: messages.getMessage(violation.messageKey(), violation.messageArgsArray(),
								violation.ruleCode(), locale);
				errors.putIfAbsent(violation.field(), violation.ruleCode());
				errorMessages.putIfAbsent(violation.field(), localized);
			}
			String separator = Locale.ENGLISH.getLanguage().equals(locale.getLanguage()) ? "; " : "；";
			detail = String.join(separator, errorMessages.values());
		} else {
			detail = messages.getMessage(errorCode.messageKey() + ".detail", safeArgs,
					errorCode.code(), locale);
		}

		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(httpStatus), detail);
		problem.setTitle(title);
		problem.setProperty("code", errorCode.code());

		List<String> argNames = errorCode.messageArgNames();
		int bound = Math.min(argNames.size(), safeArgs.length);
		for (int i = 0; i < bound; i++) {
			Object value = safeArgs[i];
			if (value != null) {
				problem.setProperty(argNames.get(i), serializeValue(value));
			}
		}

		if (extraProperties != null) {
			extraProperties.forEach((key, value) -> {
				if (value != null) {
					problem.setProperty(key, value);
				}
			});
		}

		if (!errors.isEmpty()) {
			problem.setProperty("errors", Map.copyOf(errors));
			problem.setProperty("errorMessages", Map.copyOf(errorMessages));
		}
		return problem;
	}

	private static Object serializeValue(Object value) {
		if (value instanceof Enum<?> enumValue) {
			return enumValue.name();
		}
		return value;
	}
}
