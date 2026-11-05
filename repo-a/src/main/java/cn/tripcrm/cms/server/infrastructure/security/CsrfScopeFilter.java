package cn.tripcrm.cms.server.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * CSRF 只属于后台：站点前台是完全匿名、无会话的公开读取面，
 * 让它跳过 CsrfFilter 既能避免下发无意义的 XSRF-TOKEN cookie，也不影响 CDN 缓存。
 */
public class CsrfScopeFilter extends OncePerRequestFilter {

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		if (!isAdminRequest(request)) {
			CsrfFilter.skipRequest(request);
		}
		filterChain.doFilter(request, response);
	}

	static boolean isAdminRequest(HttpServletRequest request) {
		String path = request.getRequestURI().substring(request.getContextPath().length());
		return path.startsWith("/api/admin/");
	}
}
