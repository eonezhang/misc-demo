package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.infrastructure.config.CorsProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

/** 后台这条链的构成：会话存哪里、拒绝长什么样、谁在每请求复查账号、CSRF 与 CORS 边界。 */
@Configuration(proxyBeanMethods = false)
public class StaffSecurityConfig {

	/** 会话即身份：SecurityContext 存进 HttpSession，由 Spring Session 搬到 Redis。 */
	@Bean
	SecurityContextRepository staffSecurityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	/** 登录成功后换掉登录前的会话 id，防会话固定。 */
	@Bean
	SessionAuthenticationStrategy staffSessionAuthenticationStrategy() {
		return new ChangeSessionIdAuthenticationStrategy();
	}

	@Bean
	AuthenticationProblemEntryPoint authenticationProblemEntryPoint(ObjectMapper json) {
		return new AuthenticationProblemEntryPoint(json);
	}

	/** 已登录但权限不足的 403 也走统一 problem+json，与 401 同形。 */
	@Bean
	AuthorizationProblemHandler authorizationProblemHandler(ObjectMapper json) {
		return new AuthorizationProblemHandler(json);
	}

	@Bean
	AuthenticatedSessionEstablisher authenticatedSessionEstablisher(
			SessionAuthenticationStrategy staffSessionAuthenticationStrategy,
			SecurityContextRepository staffSecurityContextRepository) {
		return new AuthenticatedSessionEstablisher(staffSessionAuthenticationStrategy, staffSecurityContextRepository);
	}

	/**
	 * 允许来源只来自环境变量白名单，携带凭据，绝不使用通配符。
	 * 白名单为空时 allowedOrigins 为空集合，任何带 Origin 的跨源请求都会被拒绝。
	 */
	@Bean
	CorsConfigurationSource staffCorsConfigurationSource(CorsProperties properties) {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(properties.allowedOrigins());
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("*"));
		configuration.setExposedHeaders(List.of("Content-Type"));
		configuration.setAllowCredentials(true);
		configuration.setMaxAge(3600L);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}

	@Bean
	SecurityFilterChain staffAdminFilterChain(HttpSecurity http,
			SecurityContextRepository staffSecurityContextRepository,
			AuthenticationProblemEntryPoint authenticationEntryPoint,
			AuthorizationProblemHandler accessDeniedHandler,
			CurrentStaffAccount currentStaffAccount,
			CorsConfigurationSource staffCorsConfigurationSource) throws Exception {
		http
				.cors(cors -> cors.configurationSource(staffCorsConfigurationSource))
				// cookie 会话下的状态变更必须带 CSRF token；登录是唯一豁免，否则无法先取得会话。
				.csrf(csrf -> csrf.spa().ignoringRequestMatchers("/api/admin/login"))
				.securityContext(context -> context.securityContextRepository(staffSecurityContextRepository))
				.authorizeHttpRequests(registry -> registry
						.requestMatchers("/api/admin/login").permitAll()
						// 建站与停用是 SUPER_ADMIN 独占（验收项 7 / ADR-0004）：判定只看 Permission。
						// 列表不绑独立权限点（权限全集无 site:list），只需登录，落到下面
						// /api/admin/** 的 .authenticated()；siteCode 本就出现在公开 URL，不额外泄露。
						.requestMatchers(HttpMethod.POST, "/api/admin/sites").hasAuthority(Permission.SITE_CREATE.code())
						.requestMatchers(HttpMethod.PATCH, "/api/admin/sites/*")
								.hasAuthority(Permission.SITE_DISABLE.code())
						// 全局角色到权限映射、平台账号治理与平台审计只属于站点之外的 SUPER_ADMIN；
						// 站点 ADMIN 没有这个平台独占权限。
						.requestMatchers("/api/admin/roles/**", "/api/admin/staff-accounts/**",
								"/api/admin/audit-logs")
								.hasAuthority(Permission.SITE_MEMBERSHIP_MANAGE.code())
						// 站点成员端点只要求登录：SUPER_ADMIN 与本站 ADMIN 的区分在应用层，
						// 这样非成员才能得到 404 而不是被 URL 规则统一成 403。
						.requestMatchers("/api/admin/**").authenticated()
						.anyRequest().permitAll())
				.exceptionHandling(handling -> handling
						.authenticationEntryPoint(authenticationEntryPoint)
						.accessDeniedHandler(accessDeniedHandler))
				.addFilterBefore(new CsrfScopeFilter(), CsrfFilter.class)
				.addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
				.addFilterAfter(new DisabledStaffAccountSessionGuard(currentStaffAccount),
						SecurityContextHolderFilter.class);
		return http.build();
	}
}
