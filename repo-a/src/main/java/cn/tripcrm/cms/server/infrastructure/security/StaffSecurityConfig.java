package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
			CurrentStaffAccount currentStaffAccount) throws Exception {
		http
				// 工单 04 建立 cookie 会话下的 CSRF 保护；此前后台只有登录这一个写操作。
				.csrf(csrf -> csrf.disable())
				.securityContext(context -> context.securityContextRepository(staffSecurityContextRepository))
				.authorizeHttpRequests(registry -> registry
						.requestMatchers("/api/admin/login").permitAll()
						.requestMatchers("/api/admin/**").authenticated()
						.anyRequest().permitAll())
				.exceptionHandling(handling -> handling.authenticationEntryPoint(authenticationEntryPoint))
				.addFilterAfter(new DisabledStaffAccountSessionGuard(currentStaffAccount),
						SecurityContextHolderFilter.class);
		return http.build();
	}
}
