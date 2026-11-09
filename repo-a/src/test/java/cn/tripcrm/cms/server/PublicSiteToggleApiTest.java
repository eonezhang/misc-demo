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
 * 公开接口的站点判别与开关（工单 02 验收项 5、6、8，ADR-0001）：
 * 公开路径必须带 /sites/{siteCode} 段；停用站点的前台整体 404；
 * 站点不存在与站点已停用表现一致，不泄露停用事实。
 */
class PublicSiteToggleApiTest extends HttpApiSeamTest {

	// @AfterEach
	void removeSites() {
		jdbc.update("delete from site");
	}

	@Test
	void aPublicRequestWithoutTheSiteDiscriminatorSegmentIsNotAccepted()
			throws IOException, InterruptedException {
		HttpResponse<String> noSegment = get("/api/public/anything");
		HttpResponse<String> noCode = get("/api/public/sites");
		HttpResponse<String> emptyCode = get("/api/public/sites/");

		assertThat(noSegment.statusCode()).isEqualTo(404);
		assertThat(noCode.statusCode()).isEqualTo(404);
		assertThat(emptyCode.statusCode()).isEqualTo(404);
	}

	@Test
	void theFrontDoorOfAnEnabledSiteIsReachable() throws IOException, InterruptedException {
		createSite("news", "News Site");

		HttpResponse<String> frontDoor = get("/api/public/sites/news");

		assertThat(frontDoor.statusCode()).isEqualTo(200);
		assertThat(jsonOf(frontDoor))
				.containsEntry("siteCode", "news")
				.containsEntry("name", "News Site");
	}

	@Test
	void everyPublicEndpointOfADisabledSiteReturns404Not403OrAnEmptyCollection()
			throws IOException, InterruptedException {
		createSite("news", "News Site");
		disableSite("news");

		for (String path : List.of("/api/public/sites/news", "/api/public/sites/news/articles",
				"/api/public/sites/news/navigation")) {
			HttpResponse<String> response = get(path);

			assertThat(response.statusCode()).as(path).isEqualTo(404);
			assertThat(response.headers().firstValue("Content-Type").orElse(""))
					.as(path).startsWith("application/problem+json");
			Map<String, Object> problem = jsonOf(response);
			assertThat(problem).as(path).containsEntry("code", "SITE_NOT_FOUND");
			assertThat(response.body()).as(path).doesNotContain("\"items\"");
		}
	}

	@Test
	void anUnknownSiteAndADisabledSiteAreIndistinguishableOnPublicEndpoints()
			throws IOException, InterruptedException {
		createSite("news", "News Site");
		disableSite("news");

		HttpResponse<String> disabled = get("/api/public/sites/news");
		HttpResponse<String> unknown = get("/api/public/sites/ghost");

		assertThat(disabled.statusCode()).isEqualTo(unknown.statusCode()).isEqualTo(404);
		assertThat(disabled.body()).as("错误体必须逐字一致，否则就是在泄露停用事实")
				.isEqualTo(unknown.body());
		assertThat(jsonOf(disabled)).containsEntry("code", "SITE_NOT_FOUND");
		assertThat(jsonOf(unknown)).containsEntry("code", "SITE_NOT_FOUND");
	}

	private void createSite(String code, String name) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode())
				.isEqualTo(200);
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + code + "\",\"name\":\"" + name + "\"}").statusCode()).isEqualTo(201);
	}

	private void disableSite(String code) throws IOException, InterruptedException {
		assertThat(patchJson("/api/admin/sites/" + code, "{\"enabled\":false}").statusCode()).isEqualTo(200);
	}
}
