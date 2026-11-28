package cn.tripcrm.cms.server.staff;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.staff.application.SuperAdminProperties;
import cn.tripcrm.cms.server.staff.domain.PlatformRole;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.staff.domain.StaffErrorCode;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.fail;

/**
 * 平台超管的出生（ADR-0004，工单 01 验收项 1、2）。
 */
class SuperAdminBootstrapTest extends HttpApiSeamTest {

	/** 形状合法的假散列：这几条用例关心的是账号自身的成立条件，不是密码学。 */
	private static final String FAKE_HASH = "$2a$12$" + "x".repeat(53);

	@Autowired
	private StaffAccountRepository accounts;

	@Test
	void firstStartCreatesExactlyOneSuperAdminStaffAccount() {
		assertThat(accountCount()).isEqualTo(1);

		Map<String, Object> account = jdbc.queryForMap("select * from staff_account where platform_role = 'SUPER_ADMIN'");
		assertThat(account)
				.containsEntry("username", BOOTSTRAP_USERNAME)
				.containsEntry("platform_role", "SUPER_ADMIN")
				.containsEntry("enabled", true);
	}

	@Test
	void bootstrapPasswordIsStoredAsBcryptCostTwelveAndPlaintextNeverReachesTheDatabase() {
		String hash = jdbc.queryForObject("select password_hash from staff_account", String.class);

		assertThat(hash)
				.as("BCrypt envelope with cost 12, per the spec's password storage decision")
				.matches("^\\$2[aby]\\$12\\$[./A-Za-z0-9]{53}$");
		assertThat(allColumnValuesOfEveryAccount()).doesNotContain(BOOTSTRAP_PASSWORD);
	}

	@Test
	void theLoginUsernameIsUniqueAcrossTheWholeDeployment() {
		StaffAccount duplicate = StaffAccount.withHashedPassword(BOOTSTRAP_USERNAME, FAKE_HASH,
				PlatformRole.SUPER_ADMIN, Instant.now());

		assertThatThrownBy(() -> accounts.save(duplicate))
				.as("username is globally unique, not per site")
				.isInstanceOfSatisfying(BusinessException.class,
						ex -> assertThat(ex.is(StaffErrorCode.STAFF_USERNAME_CONFLICT)).isTrue());
	}

	@Test
	void restartingAgainstAnAlreadyBootstrappedDatabaseStillHoldsOneSuperAdmin() {
		try (ConfigurableApplicationContext restarted = startAnotherApplication()) {
			assertThat(restarted.isActive()).isTrue();
		}

		assertThat(accountCount()).isEqualTo(1);
	}

	@Test
	void startupRefusesToRunWithoutTheBootstrapPasswordAndNamesTheEnvironmentVariable() {
		assertThatThrownBy(() -> {
			try (ConfigurableApplicationContext started = startAnotherApplication("cms.security.super-admin.password=")) {
				fail("startup should have refused, but it produced %s".formatted(started.getId()));
			}
		})
				.rootCause()
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining(SuperAdminProperties.PASSWORD_ENVIRONMENT_VARIABLE);
	}

	/**
	 * 建号接口属于工单 04，所以这条不变式目前只能在领域工厂上验：没有登录名的账号不是账号。
	 */
	@Test
	void anAccountIsNotAStaffAccountWithoutALoginUsername() {
		assertThatThrownBy(() -> StaffAccount.withHashedPassword("   ", FAKE_HASH, PlatformRole.SUPER_ADMIN,
				Instant.now()))
				.isInstanceOfSatisfying(BusinessException.class,
						ex -> assertThat(ex.is(StaffErrorCode.INVALID_STAFF_ACCOUNT)).isTrue());
		assertThatThrownBy(() -> StaffAccount.withHashedPassword(null, FAKE_HASH, PlatformRole.SUPER_ADMIN,
				Instant.now()))
				.isInstanceOfSatisfying(BusinessException.class,
						ex -> assertThat(ex.is(StaffErrorCode.INVALID_STAFF_ACCOUNT)).isTrue());
	}

	private int accountCount() {
		return jdbc.queryForObject("select count(*) from staff_account where platform_role = 'SUPER_ADMIN'",
				Integer.class);
	}

	private List<String> allColumnValuesOfEveryAccount() {
		return jdbc.queryForList("select username || '|' || password_hash || '|' || coalesce(platform_role, '')"
				+ " from staff_account", String.class);
	}
}
