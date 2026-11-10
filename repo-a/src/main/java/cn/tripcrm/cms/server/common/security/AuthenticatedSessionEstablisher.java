package cn.tripcrm.cms.server.common.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;

/** 手工登录的会话落地：先按策略换会话 id，再把 SecurityContext 交给会话仓库。 */
public class AuthenticatedSessionEstablisher implements AuthenticatedSessionWriter {

	private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
	private final SecurityContextRepository securityContextRepository;

	public AuthenticatedSessionEstablisher(SessionAuthenticationStrategy sessionAuthenticationStrategy,
			SecurityContextRepository securityContextRepository) {
		this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
		this.securityContextRepository = securityContextRepository;
	}

	@Override
	public void establish(Authentication authenticated, HttpServletRequest request, HttpServletResponse response) {
		sessionAuthenticationStrategy.onAuthentication(authenticated, request, response);
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authenticated);
		securityContextRepository.saveContext(context, request, response);
	}

	@Override
	public void terminate(HttpServletRequest request, HttpServletResponse response) {
		SecurityContextHolder.clearContext();
		securityContextRepository.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
		jakarta.servlet.http.HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
	}
}
