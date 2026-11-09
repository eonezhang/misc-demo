package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 04：同一"用户名 + 客户端 IP"5 分钟内失败 5 次后锁定 15 分钟，
 * 计数存 Redis，锁定期间的提示与密码错误可区分。
 */
class LoginRateLimitApiTest extends HttpApiSeamTest {

	private static final String LOCKED_USER = "rate-limit-locked";
	private static final String CLEARING_USER = "rate-limit-clearing";
	private static final String SCOPED_USER = "rate-limit-scoped";
	private static final String OTHER_USER = "rate-limit-other";
	private static final String AUDITED_USER = "rate-limit-audited";
	private static final String PASSWORD = "RateLimitPassword123";
	private static final String WRONG_PASSWORD = "WrongPassword999";

	// @AfterEach
	void removeAccountsAndAudit() {
		jdbc.update("delete from staff_audit_log");
		jdbc.update("delete from site_membership");
		jdbc.update("delete from staff_account where username like 'rate-limit-%'");
	}

	@Test
	void fiveFailuresLockTheUsernameAndClientIpForFifteenMinutes() throws IOException, InterruptedException {
		createAccount(LOCKED_USER);

		for (int attempt = 0; attempt < 5; attempt++) {
			HttpResponse<String> failed = postJson("/api/admin/login", loginBody(LOCKED_USER, WRONG_PASSWORD));
			assertThat(failed.statusCode()).as("failure " + (attempt + 1)).isEqualTo(401);
			assertThat(jsonOf(failed)).containsEntry("code", "BAD_CREDENTIALS");
		}

		HttpResponse<String> locked = postJson("/api/admin/login", loginBody(LOCKED_USER, WRONG_PASSWORD));
		assertThat(locked.statusCode()).isEqualTo(429);
		assertThat(jsonOf(locked))
				.as("锁定提示与密码错误可区分")
				.containsEntry("code", "LOGIN_LOCKED");

		HttpResponse<String> correctPasswordButLocked = postJson("/api/admin/login",
				loginBody(LOCKED_USER, PASSWORD));
		assertThat(correctPasswordButLocked.statusCode()).isEqualTo(429);
		assertThat(jsonOf(correctPasswordButLocked)).containsEntry("code", "LOGIN_LOCKED");

		List<String> lockKeys = redisKeysMatching("cms:login:lock:*");
		assertThat(lockKeys).as("锁定计数存 Redis").hasSize(1);
		assertThat(redisTtlSeconds(lockKeys.get(0)))
				.as("锁定 15 分钟")
				.isBetween(840L, 900L);
	}

	@Test
	void aSuccessfulLoginClearsTheFailureCounter() throws IOException, InterruptedException {
		createAccount(CLEARING_USER);

		for (int attempt = 0; attempt < 4; attempt++) {
			assertThat(postJson("/api/admin/login", loginBody(CLEARING_USER, WRONG_PASSWORD)).statusCode())
					.isEqualTo(401);
		}
		assertThat(postJson("/api/admin/login", loginBody(CLEARING_USER, PASSWORD)).statusCode()).isEqualTo(200);

		for (int attempt = 0; attempt < 4; attempt++) {
			assertThat(postJson("/api/admin/login", loginBody(CLEARING_USER, WRONG_PASSWORD)).statusCode())
					.as("成功登录清空了之前的计数").isEqualTo(401);
		}
		assertThat(postJson("/api/admin/login", loginBody(CLEARING_USER, PASSWORD)).statusCode()).isEqualTo(200);
	}

	@Test
	void theLockIsScopedToTheUsernameAndClientIp() throws IOException, InterruptedException {
		createAccount(SCOPED_USER);
		createAccount(OTHER_USER);

		for (int attempt = 0; attempt < 6; attempt++) {
			postJson("/api/admin/login", loginBody(SCOPED_USER, WRONG_PASSWORD));
		}

		assertThat(postJson("/api/admin/login", loginBody(OTHER_USER, PASSWORD)).statusCode())
				.as("另一个用户名不受影响")
				.isEqualTo(200);
	}

	@Test
	void theLockEventIsAuditable() throws IOException, InterruptedException {
		createAccount(AUDITED_USER);
		for (int attempt = 0; attempt < 6; attempt++) {
			postJson("/api/admin/login", loginBody(AUDITED_USER, WRONG_PASSWORD));
		}

		loginAsSuperAdmin();
		Map<String, Object> page = jsonOf(get("/api/admin/audit-logs?page=0&size=100"));
		List<Map<String, Object>> events = itemsOf(page);

		assertThat(events).extracting(event -> event.get("eventType"))
				.contains("LOGIN_FAILED", "LOGIN_LOCKED");
		assertThat(events).anySatisfy(event -> {
			if ("LOGIN_LOCKED".equals(event.get("eventType"))) {
				assertThat(event).containsEntry("subjectUsername", AUDITED_USER);
			}
		});
	}

	private void createAccount(String username) throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(postJson("/api/admin/staff-accounts",
				"{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}")
				.statusCode()).isEqualTo(201);
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> itemsOf(Map<String, Object> page) {
		return (List<Map<String, Object>>) page.get("items");
	}
}
