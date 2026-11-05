package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.domain.staff.Permission;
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
import tools.jackson.databind.ObjectMapper;

/** 后台这条链的构成：会话存哪里、拒绝长什么样、谁在每请求复查账号。 */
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

	@Bean
	SecurityFilterChain staffAdminFilterChain(HttpSecurity http,
			SecurityContextRepository staffSecurityContextRepository,
			AuthenticationProblemEntryPoint authenticationEntryPoint,
			AuthorizationProblemHandler accessDeniedHandler,
			CurrentStaffAccount currentStaffAccount) throws Exception {
		http
				// CSRF/CORS 与登录豁免由工单 04 统一建立（含本期新增的建站/启停写操作）；
				// 在此之前链上仍显式关闭，HTTP 主接缝也仍是 token-less 的真实会话。
				.csrf(csrf -> csrf.disable())
				.securityContext(context -> context.securityContextRepository(staffSecurityContextRepository))
				.authorizeHttpRequests(registry -> registry
						.requestMatchers("/api/admin/login").permitAll()
						// 平台级站点管理是 SUPER_ADMIN 独占：判定只看 Permission（ADR-0004）。
						// 平台权限点不可授予站点内 Role，故 site:create 事实上就是"平台超管"标记；
						// 权限全集里没有独立的 site:list 点，列表沿用 site:create，停用沿用 site:disable。
						.requestMatchers(HttpMethod.POST, "/api/admin/sites").hasAuthority(Permission.SITE_CREATE.code())
						.requestMatchers(HttpMethod.GET, "/api/admin/sites").hasAuthority(Permission.SITE_CREATE.code())
						.requestMatchers(HttpMethod.PATCH, "/api/admin/sites/*")
								.hasAuthority(Permission.SITE_DISABLE.code())
						.requestMatchers("/api/admin/**").authenticated()
						.anyRequest().permitAll())
				.exceptionHandling(handling -> handling
						.authenticationEntryPoint(authenticationEntryPoint)
						.accessDeniedHandler(accessDeniedHandler))
				.addFilterAfter(new DisabledStaffAccountSessionGuard(currentStaffAccount),
						SecurityContextHolderFilter.class);
		return http.build();
	}
}
