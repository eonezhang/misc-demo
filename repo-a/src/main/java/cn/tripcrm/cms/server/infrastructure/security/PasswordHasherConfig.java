package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.domain.staff.PasswordHasher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration(proxyBeanMethods = false)
public class PasswordHasherConfig {

	/** 强度 12：单次散列上百毫秒，在线穷举的代价因此有下限。 */
	private static final int BCRYPT_STRENGTH = 12;

	@Bean
	BCryptPasswordEncoder staffPasswordEncoder() {
		return new BCryptPasswordEncoder(BCryptPasswordEncoder.BCryptVersion.$2A, BCRYPT_STRENGTH);
	}

	@Bean
	PasswordHasher passwordHasher(BCryptPasswordEncoder encoder) {
		return new BcryptPasswordHasher(encoder);
	}
}
