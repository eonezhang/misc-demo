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
 * 工单 04：账号创建与密码策略、全局唯一登录名、停用而非删除、临时密码、
 * expectedVersion 乐观锁，以及账号变更留痕。
 */
class StaffAccountApiTest extends HttpApiSeamTest {

	private static final String NEW_ACCOUNT = "staff-account-new";
	private static final String OTHER_ACCOUNT = "staff-account-other";
	private static final String GOOD_PASSWORD = "GoodPassword123";
	private static final String TEMP_PASSWORD = "TemporaryPass456";
	private static final String SITE_CODE = "staff-account-site";
	private static final String SITE_ADMIN = "staff-account-site-admin";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	// @AfterEach
	void removeAccountsAndSites() {
		jdbc.update("delete from staff_audit_log");
		jdbc.update("delete from site_membership");
		jdbc.update("delete from site where site_code = ?", SITE_CODE);
		jdbc.update("delete from staff_account where username like 'staff-account-%'");
	}

	@Test
	void theSuperAdminCreatesAnAccountWhosePasswordIsOnlyStoredAsBcrypt()
			throws IOException, InterruptedException {
		loginAsSuperAdmin();

		HttpResponse<String> created = createAccount(NEW_ACCOUNT, GOOD_PASSWORD);

		assertThat(created.statusCode()).isEqualTo(201);
		Map<String, Object> body = jsonOf(created);
		assertThat(body)
				.containsEntry("username", NEW_ACCOUNT)
				.containsEntry("enabled", true)
				.containsEntry("platformRole", null);
		assertThat(((Number) body.get("staffAccountId")).longValue()).isPositive();
		assertThat(((Number) body.get("version")).longValue()).isZero();

		String hash = jdbc.queryForObject("select password_hash from staff_account where username = ?",
				String.class, NEW_ACCOUNT);
		assertThat(hash).matches("^\\$2[aby]\\$12\\$[./A-Za-z0-9]{53}$").isNotEqualTo(GOOD_PASSWORD);
	}

	@Test
	void theAccountListNeverExposesPasswordMaterial() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		createAndGetId(NEW_ACCOUNT, GOOD_PASSWORD);

		List<Map<String, Object>> accounts = jsonArrayOf(get("/api/admin/staff-accounts"));

		Map<String, Object> listed = accounts.stream()
				.filter(account -> NEW_ACCOUNT.equals(account.get("username")))
				.findFirst()
				.orElseThrow();
		assertThat(listed).containsKeys("staffAccountId", "username", "enabled", "version");
		assertThat(listed).doesNotContainKeys("password", "passwordHash");
	}

	@Test
	void everyPasswordRuleFailureIsReportedAsAFieldLevelError() throws IOException, InterruptedException {
		loginAsSuperAdmin();

		assertThat(errorOf(createAccount(NEW_ACCOUNT, "Short1A"), "password")).isEqualTo("PASSWORD_TOO_SHORT");
		assertThat(errorOf(createAccount(NEW_ACCOUNT, "lowercaseonly1"), "password"))
				.isEqualTo("PASSWORD_MISSING_UPPERCASE");
		assertThat(errorOf(createAccount(NEW_ACCOUNT, "UPPERCASEONLY1"), "password"))
				.isEqualTo("PASSWORD_MISSING_LOWERCASE");
		assertThat(errorOf(createAccount(NEW_ACCOUNT, "NoDigitsHereAbc"), "password"))
				.isEqualTo("PASSWORD_MISSING_DIGIT");
		assertThat(errorOf(createAccount("StrongUser123", "StrongUser123"), "password"))
				.isEqualTo("PASSWORD_EQUALS_USERNAME");
		assertThat(errorOf(createAccount(NEW_ACCOUNT, "Aa1" + "x".repeat(70)), "password"))
				.as("BCrypt 只接受 72 字节以内的密码，超长必须是字段级错误而不是 500")
				.isEqualTo("PASSWORD_TOO_LONG");
		assertThat(jdbc.queryForObject("select count(*) from staff_account where username = ?",
				Integer.class, NEW_ACCOUNT)).isZero();
	}

	@Test
	void theLoginUsernameIsGloballyUnique() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(createAccount(NEW_ACCOUNT, GOOD_PASSWORD).statusCode()).isEqualTo(201);

		HttpResponse<String> duplicate = createAccount(NEW_ACCOUNT, GOOD_PASSWORD);

		assertThat(duplicate.statusCode()).isEqualTo(409);
		assertThat(jsonOf(duplicate)).containsEntry("code", "STAFF_USERNAME_CONFLICT");
		assertThat(jdbc.queryForObject("select count(*) from staff_account where username = ?",
				Integer.class, NEW_ACCOUNT)).isEqualTo(1);
	}

	@Test
	void onlyThePlatformSuperAdminCanCreateAccounts() throws IOException, InterruptedException {
		createSite();
		addMember(SITE_ADMIN, "ADMIN");

		login(SITE_ADMIN, MEMBER_PASSWORD);
		HttpResponse<String> attempt = createAccount(NEW_ACCOUNT, GOOD_PASSWORD);

		assertThat(attempt.statusCode()).isEqualTo(403);
		assertThat(jsonOf(attempt)).containsEntry("code", "FORBIDDEN");
	}

	@Test
	void disablingAnAccountKeepsTheRowAndKillsItsLiveAndFutureSessions()
			throws IOException, InterruptedException {
		loginAsSuperAdmin();
		long id = createAndGetId(NEW_ACCOUNT, GOOD_PASSWORD);

		login(NEW_ACCOUNT, GOOD_PASSWORD);
		assertThat(get("/api/admin/me").statusCode()).isEqualTo(200);

		loginAsSuperAdmin();
		HttpResponse<String> disabled = patchJson("/api/admin/staff-accounts/" + id,
				"{\"expectedVersion\":0,\"enabled\":false}");

		assertThat(disabled.statusCode()).isEqualTo(200);
		assertThat(jsonOf(disabled))
				.containsEntry("enabled", false)
				.containsEntry("version", 1);
		assertThat(jdbc.queryForObject("select count(*) from staff_account where id = ?", Integer.class, id))
				.as("账号不物理删除")
				.isEqualTo(1);

		assertThat(delete("/api/admin/staff-accounts/" + id).statusCode()).isIn(404, 405);
		assertThat(jdbc.queryForObject("select count(*) from staff_account where id = ?", Integer.class, id))
				.isEqualTo(1);

		HttpResponse<String> login = postJson("/api/admin/login", loginBody(NEW_ACCOUNT, GOOD_PASSWORD));
		assertThat(login.statusCode()).isEqualTo(401);
		assertThat(jsonOf(login)).containsEntry("code", "ACCOUNT_DISABLED");
	}

	@Test
	void theSuperAdminSetsATemporaryPasswordAndTheOldOneStopsWorking()
			throws IOException, InterruptedException {
		loginAsSuperAdmin();
		long id = createAndGetId(NEW_ACCOUNT, GOOD_PASSWORD);

		HttpResponse<String> reset = patchJson("/api/admin/staff-accounts/" + id,
				"{\"expectedVersion\":0,\"password\":\"" + TEMP_PASSWORD + "\"}");
		assertThat(reset.statusCode()).isEqualTo(200);
		assertThat(jsonOf(reset)).containsEntry("version", 1);

		assertThat(postJson("/api/admin/login", loginBody(NEW_ACCOUNT, GOOD_PASSWORD)).statusCode())
				.isEqualTo(401);
		assertThat(postJson("/api/admin/login", loginBody(NEW_ACCOUNT, TEMP_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	@Test
	void aTemporaryPasswordStillHasToPassThePasswordPolicy() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		long id = createAndGetId(NEW_ACCOUNT, GOOD_PASSWORD);

		HttpResponse<String> weak = patchJson("/api/admin/staff-accounts/" + id,
				"{\"expectedVersion\":0,\"password\":\"weak\"}");

		assertThat(weak.statusCode()).isEqualTo(400);
		assertThat(errorOf(weak, "password")).isEqualTo("PASSWORD_TOO_SHORT");
	}

	@Test
	void aStaleExpectedVersionReturnsConflictWithTheOtherVersionAndLastModifier()
			throws IOException, InterruptedException {
		loginAsSuperAdmin();
		long id = createAndGetId(NEW_ACCOUNT, GOOD_PASSWORD);
		assertThat(patchJson("/api/admin/staff-accounts/" + id,
				"{\"expectedVersion\":0,\"enabled\":false}").statusCode()).isEqualTo(200);

		HttpResponse<String> stale = patchJson("/api/admin/staff-accounts/" + id,
				"{\"expectedVersion\":0,\"enabled\":true}");

		assertThat(stale.statusCode()).isEqualTo(409);
		Map<String, Object> problem = jsonOf(stale);
		assertThat(problem).containsEntry("code", "STAFF_ACCOUNT_VERSION_CONFLICT");
		assertThat(((Number) problem.get("currentVersion")).longValue()).isEqualTo(1);
		assertThat(problem).containsEntry("lastModifiedBy", BOOTSTRAP_USERNAME);
	}

	@Test
	void aMissingExpectedVersionIsRejectedInsteadOfBeingTreatedAsZero()
			throws IOException, InterruptedException {
		loginAsSuperAdmin();
		long id = createAndGetId(NEW_ACCOUNT, GOOD_PASSWORD);

		HttpResponse<String> missing = patchJson("/api/admin/staff-accounts/" + id,
				"{\"enabled\":false}");

		assertThat(missing.statusCode()).isEqualTo(400);
		assertThat(errorOf(missing, "expectedVersion")).isEqualTo("EXPECTED_VERSION_REQUIRED");
	}

	@Test
	void everyAccountChangeAndLoginIsAppendOnlyAuditable() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		long id = createAndGetId(NEW_ACCOUNT, GOOD_PASSWORD);
		assertThat(patchJson("/api/admin/staff-accounts/" + id,
				"{\"expectedVersion\":0,\"password\":\"" + TEMP_PASSWORD + "\"}").statusCode()).isEqualTo(200);
		assertThat(patchJson("/api/admin/staff-accounts/" + id,
				"{\"expectedVersion\":1,\"enabled\":false}").statusCode()).isEqualTo(200);

		assertThat(postJson("/api/admin/login", loginBody(NEW_ACCOUNT, TEMP_PASSWORD)).statusCode())
				.as("disabled account still rejects a correct password").isEqualTo(401);
		assertThat(postJson("/api/admin/login", loginBody(OTHER_ACCOUNT, "WrongPassword99")).statusCode())
				.isEqualTo(401);

		loginAsSuperAdmin();
		Map<String, Object> page = jsonOf(get("/api/admin/audit-logs?page=0&size=50"));

		assertThat(((Number) page.get("total")).longValue()).isGreaterThanOrEqualTo(6);
		List<Map<String, Object>> events = itemsOf(page);
		assertThat(events).extracting(event -> event.get("eventType"))
				.contains("ACCOUNT_CREATED", "PASSWORD_RESET", "ACCOUNT_DISABLED",
						"LOGIN_SUCCEEDED", "LOGIN_FAILED");
		Map<String, Object> created = eventOf(events, "ACCOUNT_CREATED", NEW_ACCOUNT);
		assertThat(created)
				.containsEntry("actorUsername", BOOTSTRAP_USERNAME)
				.containsEntry("subjectUsername", NEW_ACCOUNT);
		assertThat(created.get("occurredAt")).isNotNull();

		assertThat(patchJson("/api/admin/audit-logs", "{}").statusCode()).isIn(404, 405);
		assertThat(delete("/api/admin/audit-logs").statusCode()).isIn(404, 405);
	}

	@Test
	void aSiteAdminCannotReachThePlatformAccountEndpoints() throws IOException, InterruptedException {
		createSite();
		addMember(SITE_ADMIN, "ADMIN");
		login(SITE_ADMIN, MEMBER_PASSWORD);

		assertThat(get("/api/admin/staff-accounts").statusCode()).isEqualTo(403);
		assertThat(get("/api/admin/audit-logs").statusCode()).isEqualTo(403);
	}

	private HttpResponse<String> createAccount(String username, String password) throws IOException, InterruptedException {
		return postJson("/api/admin/staff-accounts",
				"{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}");
	}

	private long createAndGetId(String username, String password) throws IOException, InterruptedException {
		HttpResponse<String> created = createAccount(username, password);
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("staffAccountId")).longValue();
	}

	private void createSite() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + SITE_CODE + "\",\"name\":\"Staff Account Site\"}").statusCode())
				.isEqualTo(201);
	}

	private void addMember(String username, String role) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now())", username, new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4)
				.encode(MEMBER_PASSWORD));
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, SITE_CODE);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class, username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, role, created_at)"
				+ " values (?, ?, ?, now())", siteId, accountId, role);
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		login(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD);
	}

	private void login(String username, String password) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(username, password)).statusCode()).isEqualTo(200);
	}

	@SuppressWarnings("unchecked")
	private String errorOf(HttpResponse<String> response, String field) throws IOException {
		Map<String, Object> problem = jsonOf(response);
		assertThat(response.statusCode()).isEqualTo(400);
		return (String) ((Map<String, Object>) problem.get("errors")).get(field);
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> itemsOf(Map<String, Object> page) {
		return (List<Map<String, Object>>) page.get("items");
	}

	private Map<String, Object> eventOf(List<Map<String, Object>> events, String type, String subject) {
		return events.stream()
				.filter(event -> type.equals(event.get("eventType")) && subject.equals(event.get("subjectUsername")))
				.findFirst()
				.orElseThrow(() -> new AssertionError("no " + type + " for " + subject + " in " + events));
	}
}
