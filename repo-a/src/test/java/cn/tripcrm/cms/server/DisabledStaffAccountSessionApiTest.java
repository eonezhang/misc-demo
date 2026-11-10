package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.staff.application.SuperAdminBootstrap;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 停用账号（enabled=false）：已存在的会话立即失效，新会话也不给（工单 01 验收项 6）。
 */
class DisabledStaffAccountSessionApiTest extends HttpApiSeamTest {

	@Autowired
	private StaffAccountRepository accounts;

	@Autowired
	private SuperAdminBootstrap bootstrap;

	@Test
	void aDisabledAccountLosesItsLiveSessionImmediately() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode())
				.isEqualTo(200);
		assertThat(get("/api/admin/me").statusCode()).isEqualTo(200);

		disableBootstrapAccount();

		assertThat(get("/api/admin/me").statusCode()).isEqualTo(401);
	}

	@Test
	void aDisabledAccountCannotStartANewSessionEither() throws IOException, InterruptedException {
		disableBootstrapAccount();

		HttpResponse<String> login = postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD));

		assertThat(login.statusCode()).isEqualTo(401);
		assertThat(jsonOf(login)).containsEntry("code", "ACCOUNT_DISABLED");
	}

	/**
	 * 密码没验对时不许说"账号已停用"，否则错误码本身就成了用户名枚举的通道。
	 */
	@Test
	void aWrongPasswordAgainstADisabledAccountStillOnlySaysBadCredentials()
			throws IOException, InterruptedException {
		disableBootstrapAccount();

		HttpResponse<String> login = postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, "WrongPassword99"));

		assertThat(jsonOf(login)).containsEntry("code", "BAD_CREDENTIALS");
	}

	/**
	 * 账号不做物理删除，但库被人工清理时不能把活着的会话变成 500：查不到账号就是未登录。
	 */
	@Test
	void aSessionWhoseAccountIsGoneIsUnauthenticatedRatherThanAFiveHundred()
			throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode())
				.isEqualTo(200);

		jdbc.update("delete from staff_account where username = ?", BOOTSTRAP_USERNAME);

		assertThat(get("/api/admin/me").statusCode()).isEqualTo(401);
	}

	// @AfterEach
	void reactivateOrRebootstrapTheAccount() {
		bootstrap.provision();
		jdbc.update("update staff_account set enabled = true where username = ?", BOOTSTRAP_USERNAME);
	}

	private void disableBootstrapAccount() {
		StaffAccount account = accounts.findByUsername(BOOTSTRAP_USERNAME).orElseThrow();
		accounts.save(account.disable(account.id()));
	}
}
