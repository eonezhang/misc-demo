package cn.tripcrm.cms.server.infrastructure.config;

import cn.tripcrm.cms.server.domain.site.SiteRepository;
import cn.tripcrm.cms.server.infrastructure.security.PublicSiteFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

@Configuration(proxyBeanMethods = false)
public class PublicSiteFilterConfig {

	/**
	 * 公开路径都带站点判别段。这里显式按 URL 注册（而不是把过滤器交给 Spring Security 链），
	 * 闸门只覆盖 /api/public*，且排在 Spring Security 过滤器链（-100）之后、DispatcherServlet 之前。
	 */
	@Bean
	FilterRegistrationBean<PublicSiteFilter> publicSiteFilter(SiteRepository sites, ObjectMapper json) {
		FilterRegistrationBean<PublicSiteFilter> registration = new FilterRegistrationBean<>();
		registration.setFilter(new PublicSiteFilter(sites, json));
		registration.addUrlPatterns("/api/public", "/api/public/*");
		registration.setOrder(-90);
		registration.setName("publicSiteFilter");
		return registration;
	}
}
