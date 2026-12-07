package cn.tripcrm.cms.server.common.interfaces;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.BusinessException.FieldViolation;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.common.error.ErrorCode;
import cn.tripcrm.cms.server.common.error.ErrorCodeRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.MethodValidationException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 全局唯一异常处理器：统一收敛 {@link BusinessException}、Bean Validation、
 * Spring Security 认证异常及 Spring MVC 框架异常为本地化的 {@code application/problem+json}。
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
	private static final Pattern VALIDATION_TEMPLATE_PATTERN = Pattern.compile("^\\{validation\\.([A-Z0-9_]+)}$");

	private final ProblemDetailFactory problems;
	private final ErrorCodeRegistry errorCodes;
	private final LocaleResolver localeResolver;

	public GlobalExceptionHandler(ProblemDetailFactory problems, ErrorCodeRegistry errorCodes,
			LocaleResolver localeResolver) {
		this.problems = problems;
		this.errorCodes = errorCodes;
		this.localeResolver = localeResolver;
	}

	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ProblemDetail> handleBusiness(BusinessException ex, HttpServletRequest request) {
		Locale locale = resolveLocale(request);
		return problems.response(problems.from(ex, locale));
	}

	@ExceptionHandler(BadCredentialsException.class)
	public ResponseEntity<ProblemDetail> handleBadCredentials(HttpServletRequest request) {
		return problems.response(problems.problem(CommonErrorCode.BAD_CREDENTIALS, resolveLocale(request)));
	}

	@ExceptionHandler(DisabledException.class)
	public ResponseEntity<ProblemDetail> handleAccountDisabled(HttpServletRequest request) {
		return problems.response(problems.problem(CommonErrorCode.ACCOUNT_DISABLED, resolveLocale(request)));
	}

	@ExceptionHandler(MultipartException.class)
	public ResponseEntity<ProblemDetail> handleMultipart(MultipartException ex, HttpServletRequest request) {
		ErrorCode topCode = resolveInvalidRequestCode(handlerMethodOf(request));
		List<FieldViolation> violations = List.of(new FieldViolation("file", "FILE_REQUIRED"));
		return problems.response(problems.validationProblem(topCode, violations, resolveLocale(request)));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception while serving {} {}", request.getMethod(), request.getRequestURI(), ex);
		return problems.response(problems.problem(CommonErrorCode.INTERNAL_ERROR, resolveLocale(request)));
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ErrorCode topCode = resolveInvalidRequestCode(ex.getParameter().getMethod(),
				ex.getParameter().getContainingClass());
		List<FieldViolation> violations = extractBindingViolations(ex.getBindingResult());
		ProblemDetail problem = problems.validationProblem(topCode, violations, resolveLocale(request));
		return problems.objectResponse(problem);
	}

	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Method method = ex.getMethod();
		ErrorCode topCode = resolveInvalidRequestCode(method, method.getDeclaringClass());
		List<FieldViolation> violations = extractMethodValidationViolations(ex.getParameterValidationResults());
		ProblemDetail problem = problems.validationProblem(topCode, violations, resolveLocale(request));
		return problems.objectResponse(problem);
	}

	@Override
	protected ResponseEntity<Object> handleMethodValidationException(MethodValidationException ex,
			HttpHeaders headers, org.springframework.http.HttpStatus status, WebRequest request) {
		List<FieldViolation> violations = extractMethodValidationViolations(ex.getParameterValidationResults());
		ProblemDetail problem = problems.validationProblem(CommonErrorCode.INVALID_REQUEST, violations,
				resolveLocale(request));
		return problems.objectResponse(problem);
	}

	/** 读不出 JSON 时绝不回显提交内容：登录请求里可能是明文密码。 */
	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		BusinessException business = findBusinessException(ex);
		if (business != null) {
			return problems.objectResponse(problems.from(business, resolveLocale(request)));
		}
		return problems.objectResponse(
				problems.problem(CommonErrorCode.MALFORMED_REQUEST_BODY, resolveLocale(request)));
	}

	private static BusinessException findBusinessException(Throwable failure) {
		Throwable current = failure;
		while (current != null) {
			if (current instanceof BusinessException business) return business;
			current = current.getCause();
		}
		return null;
	}

	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ErrorCode code = errorCodes.find("MEDIA_TOO_LARGE").orElse(CommonErrorCode.INVALID_REQUEST);
		return problems.objectResponse(problems.problem(code, resolveLocale(request)));
	}

	@Override
	protected ResponseEntity<Object> handleMissingServletRequestPart(MissingServletRequestPartException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ErrorCode topCode = resolveInvalidRequestCode(handlerMethodOf(request));
		List<FieldViolation> violations = List.of(new FieldViolation(ex.getRequestPartName(), "FILE_REQUIRED"));
		return problems.objectResponse(problems.validationProblem(topCode, violations, resolveLocale(request)));
	}

	@Override
	protected ResponseEntity<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return problems.objectResponse(problems.problem(CommonErrorCode.INVALID_PARAMETER, resolveLocale(request),
				ex.getParameterName()));
	}

	@Override
	protected ResponseEntity<Object> handleMissingPathVariable(MissingPathVariableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return problems.objectResponse(problems.problem(CommonErrorCode.INVALID_PARAMETER, resolveLocale(request),
				ex.getVariableName()));
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String name = ex.getPropertyName() != null ? ex.getPropertyName() : "parameter";
		return problems.objectResponse(
				problems.problem(CommonErrorCode.INVALID_PARAMETER, resolveLocale(request), name));
	}

	@Override
	protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return problems.objectResponse(
				problems.problem(CommonErrorCode.METHOD_NOT_ALLOWED, resolveLocale(request), ex.getMethod()));
	}

	@Override
	protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String mediaType = ex.getContentType() != null ? ex.getContentType().toString() : "unknown";
		return problems.objectResponse(
				problems.problem(CommonErrorCode.UNSUPPORTED_MEDIA_TYPE, resolveLocale(request), mediaType));
	}

	@Override
	protected ResponseEntity<Object> handleNoResourceFoundException(NoResourceFoundException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return problems.objectResponse(problems.problem(CommonErrorCode.NOT_FOUND, resolveLocale(request)));
	}

	@Override
	protected ResponseEntity<Object> handleNoHandlerFoundException(NoHandlerFoundException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return problems.objectResponse(problems.problem(CommonErrorCode.NOT_FOUND, resolveLocale(request)));
	}

	private List<FieldViolation> extractBindingViolations(Errors errors) {
		List<FieldViolation> violations = new ArrayList<>();
		for (FieldError fieldError : errors.getFieldErrors()) {
			violations.add(toFieldViolation(fieldError.getField(), fieldError));
		}
		for (ObjectError objectError : errors.getGlobalErrors()) {
			violations.add(toFieldViolation(objectError.getObjectName(), objectError));
		}
		return sortViolations(violations);
	}

	private List<FieldViolation> extractMethodValidationViolations(List<ParameterValidationResult> results) {
		List<FieldViolation> violations = new ArrayList<>();
		for (ParameterValidationResult result : results) {
			if (result instanceof ParameterErrors parameterErrors) {
				violations.addAll(extractBindingViolations(parameterErrors));
				continue;
			}
			String fieldName = resolveParameterFieldName(result.getMethodParameter());
			for (MessageSourceResolvable error : result.getResolvableErrors()) {
				ConstraintViolation<?> cv = unwrapConstraintViolation(result, error);
				if (cv != null) {
					violations.add(fromConstraintViolation(fieldName, cv));
				} else {
					violations.add(new FieldViolation(fieldName, fallbackRuleCode(error)));
				}
			}
		}
		return sortViolations(violations);
	}

	private FieldViolation toFieldViolation(String field, ObjectError error) {
		ConstraintViolation<?> cv = unwrapConstraintViolation(error);
		if (cv != null) {
			return fromConstraintViolation(field, cv);
		}
		if (error instanceof FieldError fieldError && fieldError.isBindingFailure()) {
			return new FieldViolation(field, "INVALID_FORMAT");
		}
		return new FieldViolation(field, fallbackRuleCode(error));
	}

	private static FieldViolation fromConstraintViolation(String field, ConstraintViolation<?> violation) {
		String ruleCode = extractRuleCode(violation.getMessageTemplate());
		if (ruleCode == null) {
			ruleCode = "INVALID_VALUE";
		}
		return FieldViolation.preResolved(field, ruleCode, violation.getMessage());
	}

	private static String extractRuleCode(String messageTemplate) {
		if (messageTemplate == null) {
			return null;
		}
		Matcher matcher = VALIDATION_TEMPLATE_PATTERN.matcher(messageTemplate.strip());
		return matcher.matches() ? matcher.group(1) : null;
	}

	private static ConstraintViolation<?> unwrapConstraintViolation(ObjectError error) {
		try {
			return error.unwrap(ConstraintViolation.class);
		} catch (IllegalArgumentException _) {
			return null;
		}
	}

	private static ConstraintViolation<?> unwrapConstraintViolation(ParameterValidationResult result,
			MessageSourceResolvable error) {
		try {
			return result.unwrap(error, ConstraintViolation.class);
		} catch (RuntimeException _) {
			return null;
		}
	}

	private static String fallbackRuleCode(MessageSourceResolvable error) {
		String[] codes = error.getCodes();
		if (codes != null && codes.length > 0) {
			String primary = codes[codes.length - 1];
			return switch (primary) {
				case "NotNull", "NotBlank", "NotEmpty" -> "REQUIRED";
				case "Min", "Max", "Range", "Size" -> "OUT_OF_RANGE";
				default -> "INVALID_VALUE";
			};
		}
		return "INVALID_VALUE";
	}

	private static String resolveParameterFieldName(MethodParameter parameter) {
		RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
		if (requestParam != null) {
			if (!requestParam.name().isBlank()) {
				return requestParam.name();
			}
			if (!requestParam.value().isBlank()) {
				return requestParam.value();
			}
		}
		PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
		if (pathVariable != null) {
			if (!pathVariable.name().isBlank()) {
				return pathVariable.name();
			}
			if (!pathVariable.value().isBlank()) {
				return pathVariable.value();
			}
		}
		String name = parameter.getParameterName();
		return name != null ? name : "arg" + parameter.getParameterIndex();
	}

	private static List<FieldViolation> sortViolations(List<FieldViolation> violations) {
		return violations.stream()
				.sorted(Comparator.comparing(FieldViolation::field)
						.thenComparingInt(v -> violationPriority(v.ruleCode()))
						.thenComparing(FieldViolation::ruleCode))
				.toList();
	}

	/** 同一字段同时触发空值与格式/长度校验时，优先保留 *_REQUIRED 规则码。 */
	private static int violationPriority(String ruleCode) {
		if ("REQUIRED".equals(ruleCode) || ruleCode.endsWith("_REQUIRED")) {
			return 0;
		}
		if (ruleCode.endsWith("_TOO_LONG") || ruleCode.endsWith("_OUT_OF_RANGE")) {
			return 1;
		}
		return 2;
	}

	private ErrorCode resolveInvalidRequestCode(HandlerMethod handlerMethod) {
		if (handlerMethod == null) {
			return CommonErrorCode.INVALID_REQUEST;
		}
		return resolveInvalidRequestCode(handlerMethod.getMethod(), handlerMethod.getBeanType());
	}

	private ErrorCode resolveInvalidRequestCode(Method method, Class<?> controllerClass) {
		if (method != null) {
			InvalidRequestCode methodAnnotation = AnnotationUtils.findAnnotation(method, InvalidRequestCode.class);
			if (methodAnnotation != null) {
				return errorCodes.require(methodAnnotation.value());
			}
		}
		if (controllerClass != null) {
			InvalidRequestCode classAnnotation = AnnotationUtils.findAnnotation(controllerClass,
					InvalidRequestCode.class);
			if (classAnnotation != null) {
				return errorCodes.require(classAnnotation.value());
			}
		}
		return CommonErrorCode.INVALID_REQUEST;
	}

	private static HandlerMethod handlerMethodOf(HttpServletRequest request) {
		return request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE) instanceof HandlerMethod hm
				? hm
				: null;
	}

	private static HandlerMethod handlerMethodOf(WebRequest request) {
		if (request instanceof ServletWebRequest servletWebRequest) {
			return handlerMethodOf(servletWebRequest.getRequest());
		}
		return null;
	}

	private Locale resolveLocale(HttpServletRequest request) {
		return localeResolver.resolveLocale(request);
	}

	private Locale resolveLocale(WebRequest request) {
		if (request instanceof ServletWebRequest servletWebRequest) {
			return localeResolver.resolveLocale(servletWebRequest.getRequest());
		}
		return LocaleContextHolder.getLocale();
	}
}
