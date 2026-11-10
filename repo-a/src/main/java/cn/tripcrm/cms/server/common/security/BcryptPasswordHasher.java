package cn.tripcrm.cms.server.common.security;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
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
