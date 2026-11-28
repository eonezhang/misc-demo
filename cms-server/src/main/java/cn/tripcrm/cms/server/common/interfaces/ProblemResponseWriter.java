package cn.tripcrm.cms.server.common.interfaces;

import cn.tripcrm.cms.server.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 过滤器层（Spring Security 入口与公开站点判别闸门）共用的 problem+json 写出器。
 * 使用 {@link LocaleResolver} 而不是 {@code LocaleContextHolder}，避免过滤器阶段受 JVM 默认 Locale 影响。
 */
@Component
public class ProblemResponseWriter {

	private final ProblemDetailFactory factory;
	private final LocaleResolver localeResolver;
	private final ObjectMapper json;

	public ProblemResponseWriter(ProblemDetailFactory factory, LocaleResolver localeResolver, ObjectMapper json) {
		this.factory = factory;
		this.localeResolver = localeResolver;
		this.json = json;
	}

	public void write(HttpServletRequest request, HttpServletResponse response, ErrorCode code, Object... args)
			throws IOException {
		Locale locale = localeResolver.resolveLocale(request);
		ProblemDetail problem = factory.problem(code, locale, args);
		response.setStatus(problem.getStatus());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		json.writeValue(response.getOutputStream(), problem);
	}
}
