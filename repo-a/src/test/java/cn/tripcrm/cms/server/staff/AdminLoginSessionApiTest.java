package cn.tripcrm.cms.server.staff;

import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 登录、会话与身份（工单 01 验收项 3、4、5）。
 */
class AdminLoginSessionApiTest extends HttpApiSeamTest {

	private static final List<String> SUPER_ADMIN_PERMISSIONS =
			List.of("site:create", "site:disable", "siteMembership:manage");

	@Test
	void loginWithBootstrapCredentialsIssuesASessionCookieCarriedByRedis() throws IOException, InterruptedException {
		HttpResponse<String> login = postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD));

		assertThat(login.statusCode()).isEqualTo(200);
		assertThat(setCookieHeaders(login).toString()).contains("SESSION=");
		assertThat(sessionCookieValue()).isNotBlank();

		String sessionKey = redisSessionKeyForCookie();
		assertThat(redisKeysMatching("cms:session:sessions:*"))
				.as("Spring Session Redis holds the session, not the JVM heap")
				.contains(sessionKey);
		assertThat(redisTtlSeconds(sessionKey))
				.as("idle expiry armed by spring.session.timeout=30m")
				.isBetween(1500L, 1800L);
	}

	/**
	 * 单看 30 分钟这条数字分不出它是配出来的还是 Spring Session 自己的默认值，
	 * 所以另起一个部署配成 2 分钟，看会话是否跟着走。
	 */
	@Test
	void theIdleSessionTimeoutFollowsConfigurationRatherThanTheFrameworksOwnDefault()
			throws IOException, InterruptedException {
		try (ConfigurableApplicationContext deployment = startAnotherApplication("spring.session.timeout=2m")) {
			assertThat(postJsonAt(originOf(deployment), "/api/admin/login",
					loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode()).isEqualTo(200);

			assertThat(redisTtlSeconds(redisSessionKeyForCookie()))
					.as("the configured two minutes, not the framework default")
					.isBetween(60L, 120L);
		}
	}

	@Test
	void loggingInAgainReplacesTheSessionIdentifierInsteadOfReusingTheSignedInOne()
			throws IOException, InterruptedException {
		postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD));
		String sessionBeforeRelogin = currentSessionId();

		HttpResponse<String> relogin = postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD));

		assertThat(relogin.statusCode()).isEqualTo(200);
		assertThat(currentSessionId())
				.as("session fixation: the id that existed before authentication must not survive it")
				.isNotEqualTo(sessionBeforeRelogin);
		assertThat(get("/api/admin/me").statusCode()).isEqualTo(200);
	}

	@Test
	void loginWithWrongPasswordIsRejectedWithProblemJsonAndMachineReadableCode() throws IOException, InterruptedException {
		HttpResponse<String> login = postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, "WrongPassword99"));

		assertThat(login.statusCode()).isEqualTo(401);
		assertThat(jsonOf(login)).containsEntry("code", "BAD_CREDENTIALS").containsEntry("status", 401);
		assertThat(sessionCookieValue()).isNull();
	}

	@Test
	void loginWithoutAUsernameIsRejectedWithoutSayingAnythingAboutThePassword()
			throws IOException, InterruptedException {
		HttpResponse<String> blank = postJson("/api/admin/login", loginBody("   ", BOOTSTRAP_PASSWORD));
		HttpResponse<String> absent = postJson("/api/admin/login", "{\"password\":\"" + BOOTSTRAP_PASSWORD + "\"}");

		assertThat(blank.statusCode()).isEqualTo(401);
		assertThat(absent.statusCode()).isEqualTo(401);
		assertThat(jsonOf(blank)).containsEntry("code", "BAD_CREDENTIALS");
		assertThat(jsonOf(absent)).containsEntry("code", "BAD_CREDENTIALS");
	}

	@Test
	void malformedLoginBodyIsRejectedWithProblemJsonAndMachineReadableCode() throws IOException, InterruptedException {
		HttpResponse<String> login = postJson("/api/admin/login", "username=platform&password=hunter2");

		assertThat(login.statusCode()).isEqualTo(400);
		assertThat(login.headers().firstValue("Content-Type").orElse("")).startsWith("application/problem+json");
		assertThat(jsonOf(login)).containsEntry("code", "MALFORMED_REQUEST_BODY");
	}

	@Test
	void theSessionCookieIsNotReadableFromScript() throws IOException, InterruptedException {
		HttpResponse<String> login = postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD));

		assertThat(setCookieHeaders(login).toString())
				.as("后台是 cookie 会话：会话 cookie 不允许被页面脚本读取")
				.containsIgnoringCase("HttpOnly");
	}

	@Test
	void anonymousAdminRequestIsRejectedWithProblemJsonAndMachineReadableCode() throws IOException, InterruptedException {
		HttpResponse<String> me = get("/api/admin/me");

		assertThat(me.statusCode()).isEqualTo(401);
		assertThat(me.headers().firstValue("Content-Type").orElse("")).startsWith("application/problem+json");
		assertThat(jsonOf(me)).containsEntry("code", "AUTHENTICATION_REQUIRED").containsEntry("status", 401);
	}

	@Test
	void everyRejectedAdminPathCarriesTheSameProblemShape() throws IOException, InterruptedException {
		HttpResponse<String> unknownAdminPath = get("/api/admin/nothing-here-yet");

		assertThat(unknownAdminPath.statusCode()).isEqualTo(401);
		assertThat(unknownAdminPath.headers().firstValue("Content-Type").orElse("")).startsWith("application/problem+json");
		assertThat(jsonOf(unknownAdminPath)).containsEntry("code", "AUTHENTICATION_REQUIRED");
	}

	@Test
	void meReturnsIdentityAndItsPermissionSet() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode())
				.isEqualTo(200);

		HttpResponse<String> me = get("/api/admin/me");

		assertThat(me.statusCode()).isEqualTo(200);
		Map<String, Object> identity = jsonOf(me);
		assertThat(identity)
				.containsEntry("username", BOOTSTRAP_USERNAME)
				.containsEntry("platformRole", "SUPER_ADMIN");
		assertThat(identity.get("staffAccountId")).isNotNull();
		assertThat(stringListOf(identity, "permissions")).containsExactlyInAnyOrderElementsOf(SUPER_ADMIN_PERMISSIONS);
	}

	@Test
	void logoutInvalidatesTheSessionInRedisAndRejectsSubsequentAdminRequests() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode())
				.isEqualTo(200);
		assertThat(get("/api/admin/me").statusCode()).isEqualTo(200);

		HttpResponse<String> logout = postJson("/api/admin/logout", "{}");
		assertThat(logout.statusCode()).isEqualTo(204);

		HttpResponse<String> meAfterLogout = get("/api/admin/me");
		assertThat(meAfterLogout.statusCode()).isEqualTo(401);
		assertThat(jsonOf(meAfterLogout)).containsEntry("code", "AUTHENTICATION_REQUIRED");
	}

	private List<String> setCookieHeaders(HttpResponse<String> response) {
		return response.headers().allValues("set-cookie");
	}
}
