package dev.microkernel.app;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
public class PluginSecurityConfiguration {
	@Bean
	SecurityFilterChain platformSecurityFilterChain(HttpSecurity http) throws Exception {
		return http
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
						.requestMatchers("/actuator/**").hasRole("PLATFORM_ADMIN")
						.requestMatchers("/api/platform/plugins", "/api/platform/plugins/**").hasRole("PLATFORM_ADMIN")
						.anyRequest().permitAll())
				.httpBasic(Customizer.withDefaults())
				.build();
	}
}