package cn.tripcrm.cms.server.application.staff;

import cn.tripcrm.cms.server.domain.staff.PasswordHasher;
import cn.tripcrm.cms.server.domain.staff.PlatformRole;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/** 唯一的 SUPER_ADMIN 出生地：已存在则不再创建，重启幂等。 */
@Service
public class SuperAdminBootstrap {

	private static final Logger log = LoggerFactory.getLogger(SuperAdminBootstrap.class);

	private final SuperAdminProperties properties;
	private final StaffAccountRepository accounts;
	private final PasswordHasher passwordHasher;
	private final Clock clock;

	public SuperAdminBootstrap(SuperAdminProperties properties, StaffAccountRepository accounts,
			PasswordHasher passwordHasher, Clock clock) {
		this.properties = properties;
		this.accounts = accounts;
		this.passwordHasher = passwordHasher;
		this.clock = clock;
	}

	@Transactional
	public void provision() {
		if (accounts.existsWithPlatformRole(PlatformRole.SUPER_ADMIN)) {
			log.debug("SUPER_ADMIN already exists; bootstrap does nothing on this start");
			return;
		}
		StaffAccount superAdmin = StaffAccount.withHashedPassword(
				properties.username(),
				passwordHasher.hash(properties.password()),
				PlatformRole.SUPER_ADMIN,
				Instant.now(clock));
		accounts.save(superAdmin);
		log.info("Bootstrapped the platform SUPER_ADMIN account '{}'", superAdmin.username());
	}
}
