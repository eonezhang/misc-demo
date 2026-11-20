package cn.tripcrm.cms.server.common.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;

/** 出站端口：把一次成功的认证落成会话。谁存会话、存哪里，用例不关心。 */
public interface AuthenticatedSessionWriter {

	void establish(Authentication authenticated, HttpServletRequest request, HttpServletResponse response);

	void terminate(HttpServletRequest request, HttpServletResponse response);
}
