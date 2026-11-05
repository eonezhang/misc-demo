package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 会话快照不能替账号续命：每个请求都回库确认账号仍然有效，停用即作废会话。
 */
public class DisabledStaffAccountSessionGuard extends OncePerRequestFilter {

	private final CurrentStaffAccount currentStaffAccount;

	public DisabledStaffAccountSessionGuard(CurrentStaffAccount currentStaffAccount) {
		this.currentStaffAccount = currentStaffAccount;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && !currentStaffAccount.stillAuthorised(authentication)) {
			revoke(request);
		}
		filterChain.doFilter(request, response);
	}

	private void revoke(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		SecurityContextHolder.clearContext();
	}
}
