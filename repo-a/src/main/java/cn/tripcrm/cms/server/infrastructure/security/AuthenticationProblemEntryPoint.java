package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

/**
 * 过滤器链上的拒绝发生在 MVC 之前，因此这里的 401 也必须自己写成 problem+json。
 */
public class AuthenticationProblemEntryPoint implements AuthenticationEntryPoint {

	private final ObjectMapper json;

	public AuthenticationProblemEntryPoint(ObjectMapper json) {
		this.json = json;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException {
		response.setStatus(ApiErrorCode.AUTHENTICATION_REQUIRED.status().value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		json.writeValue(response.getWriter(), ApiErrorCode.AUTHENTICATION_REQUIRED.problem());
	}
}
