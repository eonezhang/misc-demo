package cn.tripcrm.cms.server.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 让 CSRF token 在每一个后台请求上都被物化：登录（豁免 CSRF）与 GET 不会经过验证路径，
 * 前端因此能在登录响应里就拿到可回填到 X-XSRF-TOKEN 头的值。
 */
public class CsrfCookieFilter extends OncePerRequestFilter {

	/** 只服务后台：站点前台必须保持匿名、无会话、可被 CDN 缓存的响应。 */
	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !CsrfScopeFilter.isAdminRequest(request);
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
		if (token != null) {
			token.getToken();
		}
		filterChain.doFilter(request, response);
	}
}
