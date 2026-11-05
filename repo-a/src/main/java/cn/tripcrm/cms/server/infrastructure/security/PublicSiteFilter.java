package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.application.site.SiteContext;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.site.SiteRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.lang.ScopedValue;

/**
 * 公开接口的站点判别闸门（ADR-0001）：公开路径必须带 /sites/{siteCode} 段；
 * 标识缺失、站点不存在、站点已停用一律返回同一个 404 problem+json，不泄露停用事实。
 * 启用的站点绑定到 currentSite ScopedValue，供下游 domain/application 读取。
 */
public class PublicSiteFilter extends OncePerRequestFilter {

	private static final String PUBLIC_SITES_PREFIX = "/api/public/sites/";

	private final SiteRepository sites;
	private final ObjectMapper json;

	public PublicSiteFilter(SiteRepository sites, ObjectMapper json) {
		this.sites = sites;
		this.json = json;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String siteCode = siteCodeFrom(request);
		Site site = siteCode == null ? null : sites.findByCode(siteCode).orElse(null);
		if (site == null || !site.enabled()) {
			writeSiteNotFound(response);
			return;
		}
		// ScopedValue 绑定必须包住整条下游链；call 允许链里抛出的受检异常原样传播。
		try {
			ScopedValue.where(SiteContext.CURRENT_SITE, site).<Void, Exception>call(() -> {
				chain.doFilter(request, response);
				return null;
			});
		} catch (RuntimeException | Error e) {
			throw e;
		} catch (IOException e) {
			throw e;
		} catch (ServletException e) {
			throw e;
		} catch (Exception e) {
			throw new ServletException(e);
		}
	}

	private String siteCodeFrom(HttpServletRequest request) {
		String path = request.getRequestURI().substring(request.getContextPath().length());
		if (!path.startsWith(PUBLIC_SITES_PREFIX)) {
			return null;
		}
		String rest = path.substring(PUBLIC_SITES_PREFIX.length());
		int slash = rest.indexOf('/');
		String siteCode = slash < 0 ? rest : rest.substring(0, slash);
		return siteCode.isBlank() ? null : siteCode;
	}

	private void writeSiteNotFound(HttpServletResponse response) throws IOException {
		response.setStatus(ApiErrorCode.SITE_NOT_FOUND.status().value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		json.writeValue(response.getWriter(), ApiErrorCode.SITE_NOT_FOUND.problem());
	}
}
