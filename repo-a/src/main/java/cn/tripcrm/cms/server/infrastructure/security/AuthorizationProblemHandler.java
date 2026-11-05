package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

/** 已登录但权限不足的 403 也写成 problem+json，与过滤器层的 401 同形。 */
public class AuthorizationProblemHandler implements AccessDeniedHandler {

	private final ObjectMapper json;

	public AuthorizationProblemHandler(ObjectMapper json) {
		this.json = json;
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) throws IOException {
		response.setStatus(ApiErrorCode.FORBIDDEN.status().value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		json.writeValue(response.getWriter(), ApiErrorCode.FORBIDDEN.problem());
	}
}
