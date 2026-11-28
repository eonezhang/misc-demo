package cn.tripcrm.cms.server.common.security;

import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.common.interfaces.ProblemResponseWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

/**
 * 过滤器链上的拒绝发生在 MVC 之前，因此这里的 401 也必须通过 {@link ProblemResponseWriter} 写成 problem+json。
 */
public class AuthenticationProblemEntryPoint implements AuthenticationEntryPoint {

	private final ProblemResponseWriter writer;

	public AuthenticationProblemEntryPoint(ProblemResponseWriter writer) {
		this.writer = writer;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException {
		writer.write(request, response, CommonErrorCode.AUTHENTICATION_REQUIRED);
	}
}
