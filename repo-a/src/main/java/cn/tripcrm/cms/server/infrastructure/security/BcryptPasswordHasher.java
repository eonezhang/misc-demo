package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.domain.staff.PasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class BcryptPasswordHasher implements PasswordHasher {

	private final BCryptPasswordEncoder encoder;

	BcryptPasswordHasher(BCryptPasswordEncoder encoder) {
		this.encoder = encoder;
	}

	@Override
	public String hash(String rawPassword) {
		return encoder.encode(rawPassword);
	}
}
