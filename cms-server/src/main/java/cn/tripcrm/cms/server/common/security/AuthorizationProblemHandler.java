package cn.tripcrm.cms.server.common.security;

import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.common.interfaces.ProblemResponseWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

/** 已登录但权限不足的 403 也通过 {@link ProblemResponseWriter} 写成 problem+json，与过滤器层的 401 同形。 */
public class AuthorizationProblemHandler implements AccessDeniedHandler {

	private final ProblemResponseWriter writer;

	public AuthorizationProblemHandler(ProblemResponseWriter writer) {
		this.writer = writer;
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) throws IOException {
		writer.write(request, response, CommonErrorCode.FORBIDDEN);
	}
}
