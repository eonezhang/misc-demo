package cn.tripcrm.cms.server.common;

import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 统一错误处理与国际化契约验证：默认简体中文，支持 Accept-Language: en，不支持的语言回落中文；
 * 过滤器层与 MVC 层共用同一套 problem+json 结构与 UTF-8 输出。
 */
class ProblemDetailI18nApiTest extends HttpApiSeamTest {

	@Test
	void filterLayerProblemDetailsDefaultToChineseAndNegotiateEnglishViaAcceptLanguage() throws Exception {
		HttpResponse<String> zhMe = get("/api/admin/me");
		assertThat(zhMe.statusCode()).isEqualTo(401);
		Map<String, Object> zhMeBody = jsonOf(zhMe);
		assertThat(zhMeBody)
				.containsEntry("code", "AUTHENTICATION_REQUIRED")
				.containsEntry("title", "需要身份认证")
				.containsEntry("detail", "该请求需要已登录的员工账号。");

		HttpResponse<String> enMe = getWithAcceptLanguage("/api/admin/me", "en-US");
		assertThat(enMe.statusCode()).isEqualTo(401);
		assertThat(jsonOf(enMe))
				.containsEntry("code", "AUTHENTICATION_REQUIRED")
				.containsEntry("title", "Authentication required")
				.containsEntry("detail", "The request needs an authenticated staff account.");

		HttpResponse<String> frSite = getWithAcceptLanguage("/api/public/sites/no-such-site/articles", "fr-FR");
		assertThat(frSite.statusCode()).isEqualTo(404);
		assertThat(jsonOf(frSite))
				.containsEntry("code", "SITE_NOT_FOUND")
				.containsEntry("title", "站点不存在或不可用");

		HttpResponse<String> enSite = getWithAcceptLanguage("/api/public/sites/no-such-site/articles", "en");
		assertThat(enSite.statusCode()).isEqualTo(404);
		assertThat(jsonOf(enSite))
				.containsEntry("code", "SITE_NOT_FOUND")
				.containsEntry("title", "Site not found");
	}

	@Test
	void mvcLayerFrameworkAndSecurityErrorsReturnLocalizedProblemJson() throws Exception {
		HttpResponse<String> zhBadCreds = postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, "WrongPass123"));
		assertThat(zhBadCreds.statusCode()).isEqualTo(401);
		assertThat(jsonOf(zhBadCreds))
				.containsEntry("code", "BAD_CREDENTIALS")
				.containsEntry("title", "凭据无效");

		HttpResponse<String> enMalformed = postJsonWithAcceptLanguage("/api/admin/login", "not-json", "en");
		assertThat(enMalformed.statusCode()).isEqualTo(400);
		assertThat(jsonOf(enMalformed))
				.containsEntry("code", "MALFORMED_REQUEST_BODY")
				.containsEntry("title", "Malformed request body");

		HttpResponse<String> methodNotAllowed = get("/api/admin/login");
		assertThat(methodNotAllowed.statusCode()).isEqualTo(405);
		Map<String, Object> methodBody = jsonOf(methodNotAllowed);
		assertThat(methodBody)
				.containsEntry("code", "METHOD_NOT_ALLOWED")
				.containsEntry("method", "GET");
		assertThat((String) methodBody.get("detail")).contains("GET");
	}
}
