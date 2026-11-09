package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 04：cookie 会话下的状态变更必须带 CSRF token，登录接口豁免；
 * CORS 允许来源取自环境变量白名单、携带凭据，白名单为空时不放行任何跨源请求。
 */
class CsrfAndCorsApiTest extends HttpApiSeamTest {

	private static final String SITE = "csrf-site";

	// @AfterEach
	void removeSites() {
		jdbc.update("delete from site_membership");
		jdbc.update("delete from site where site_code = ?", SITE);
	}

	@Test
	void aStateChangingRequestWithoutTheCsrfTokenIsRejected() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(csrfTokenValue()).as("登录响应下发可被页面脚本读取的 CSRF token").isNotBlank();

		HttpResponse<String> rejected = postJsonWithoutCsrf("/api/admin/sites",
				"{\"siteCode\":\"" + SITE + "\",\"name\":\"CSRF Site\"}");

		assertThat(rejected.statusCode()).isEqualTo(403);
		assertThat(rejected.headers().firstValue("Content-Type").orElse(""))
				.startsWith("application/problem+json");
		assertThat(jsonOf(rejected)).containsEntry("code", "FORBIDDEN");
		assertThat(jdbc.queryForObject("select count(*) from site where site_code = ?", Integer.class, SITE))
				.as("被拒绝的请求没有产生副作用")
				.isZero();

		HttpResponse<String> accepted = postJson("/api/admin/sites",
				"{\"siteCode\":\"" + SITE + "\",\"name\":\"CSRF Site\"}");
		assertThat(accepted.statusCode()).isEqualTo(201);
	}

	@Test
	void everyStateChangingMethodIsProtectedButLoginIsExempt() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + SITE + "\",\"name\":\"CSRF Site\"}").statusCode()).isEqualTo(201);

		assertThat(patchJsonWithoutCsrf("/api/admin/sites/" + SITE, "{\"enabled\":false}").statusCode())
				.isEqualTo(403);
		assertThat(putJsonWithoutCsrf("/api/admin/sites/" + SITE + "/config/tagline",
				"{\"expectedVersion\":0,\"value\":\"x\"}").statusCode()).isEqualTo(403);
		assertThat(deleteWithoutCsrf("/api/admin/sites/" + SITE + "/members/995544").statusCode())
				.isEqualTo(403);

		// 全新客户端：没有任何 CSRF cookie，登录仍然可用。
		assertThat(postJsonWithoutCsrf("/api/admin/login",
				loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode()).isEqualTo(200);
		assertThat(postJsonWithoutCsrf("/api/admin/login",
				loginBody(BOOTSTRAP_USERNAME, "WrongPassword99")).statusCode()).isEqualTo(401);
	}

	@Test
	void aWhitelistedOriginGetsCredentialedCorsAndAnUnlistedOriginDoesNot()
			throws IOException, InterruptedException {
		HttpResponse<String> preflight = preflightAt(origin(), "/api/admin/sites", ALLOWED_CORS_ORIGIN, "POST");

		assertThat(preflight.statusCode()).isEqualTo(200);
		assertThat(preflight.headers().firstValue("Access-Control-Allow-Origin"))
				.contains(ALLOWED_CORS_ORIGIN);
		assertThat(preflight.headers().firstValue("Access-Control-Allow-Credentials")).contains("true");
		assertThat(preflight.headers().firstValue("Access-Control-Allow-Methods").orElse(""))
				.contains("POST");

		HttpResponse<String> deniedPreflight = preflightAt(origin(), "/api/admin/sites",
				"https://evil.example", "POST");
		assertThat(deniedPreflight.statusCode()).isEqualTo(403);
		assertThat(deniedPreflight.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();

		loginAsSuperAdmin();
		HttpResponse<String> allowedActual = getWithOrigin("/api/admin/me", ALLOWED_CORS_ORIGIN);
		assertThat(allowedActual.statusCode()).isEqualTo(200);
		assertThat(allowedActual.headers().firstValue("Access-Control-Allow-Origin"))
				.contains(ALLOWED_CORS_ORIGIN)
				.isNotEqualTo("*");
	}

	@Test
	void anEmptyOriginWhitelistAllowsNoCrossOriginRequestAtAll() throws IOException, InterruptedException {
		try (ConfigurableApplicationContext deployment =
					 startAnotherApplication("cms.security.cors.allowed-origins=")) {
			HttpResponse<String> preflight = preflightAt(originOf(deployment), "/api/admin/sites",
					ALLOWED_CORS_ORIGIN, "POST");

			assertThat(preflight.statusCode()).isEqualTo(403);
			assertThat(preflight.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();

			HttpResponse<String> actual = getAtWithOrigin(originOf(deployment), "/api/admin/me",
					ALLOWED_CORS_ORIGIN);
			assertThat(actual.statusCode()).isEqualTo(403);
			assertThat(actual.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
		}
	}

	@Test
	void publicSiteResponsesCarryNoCsrfCookieBecauseTheFrontSiteIsSessionless()
			throws IOException, InterruptedException {
		HttpResponse<String> publicResponse = get("/api/public/sites/no-such-site/config");

		assertThat(publicResponse.headers().allValues("set-cookie").toString())
				.as("公开接口不因后台 CSRF 机制而变得不可缓存")
				.doesNotContain("XSRF-TOKEN");
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
	}
}
