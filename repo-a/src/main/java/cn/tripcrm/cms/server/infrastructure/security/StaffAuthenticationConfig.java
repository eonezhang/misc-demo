package cn.tripcrm.cms.server.infrastructure.security;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class StaffAuthenticationConfig {

	@Bean
	AuthenticationManager staffAuthenticationManager(StaffAccountUserDetailsService userDetailsService,
			BCryptPasswordEncoder staffPasswordEncoder) {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
		provider.setPasswordEncoder(staffPasswordEncoder);
		return new ProviderManager(provider);
	}
}
