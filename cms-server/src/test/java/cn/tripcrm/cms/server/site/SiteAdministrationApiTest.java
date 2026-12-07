package cn.tripcrm.cms.server.site;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 平台级站点管理（工单 02 验收项 1、2、3、4、7）：建站只收 code+名称、
 * code 全局唯一、列出全部站点及启停、PATCH 停用与重新启用、只有 SUPER_ADMIN 能做。
 */
class SiteAdministrationApiTest extends HttpApiSeamTest {

	private static final String PLAIN_STAFF_USERNAME = "plain-staff-account";
	private static final String PLAIN_PASSWORD = "MemberPassword123";

	@Autowired
	private PasswordHasher passwordHasher;

	@Test
	void superAdminCreatesASiteWithOnlyCodeAndName() throws IOException, InterruptedException {
		loginAsSuperAdmin();

		HttpResponse<String> created = postJson("/api/admin/sites", createSiteJson("news", "News Site"));

		assertThat(created.statusCode()).isEqualTo(201);
		Map<String, Object> body = jsonOf(created);
		assertThat(body)
				.containsEntry("siteCode", "news")
				.containsEntry("name", "News Site")
				.containsEntry("enabled", true);
		assertThat(jdbc.queryForList("""
				select role.code from rbac_role role join site on site.id = role.site_id
				where site.site_code = 'news'
				""", String.class)).containsExactlyInAnyOrder("EDITOR", "AUDITOR", "ADMIN");
		assertThat(jdbc.queryForList("""
				select permission.permission from rbac_role_permission permission
				join rbac_role role on role.id = permission.role_id
				join site on site.id = role.site_id
				where site.site_code = 'news' and role.code = 'ADMIN'
				""", String.class)).contains("role:manage", "staffAccount:manage");
	}

	@Test
	void duplicateSiteCodeIsRejectedWithProblemJsonAndAMachineReadableCode()
			throws IOException, InterruptedException {
		loginAsSuperAdmin();
		postJson("/api/admin/sites", createSiteJson("news", "News Site"));

		HttpResponse<String> duplicate = postJson("/api/admin/sites", createSiteJson("news", "Another Site"));

		assertThat(duplicate.statusCode()).isEqualTo(409);
		assertThat(duplicate.headers().firstValue("Content-Type").orElse(""))
				.startsWith("application/problem+json");
		assertThat(jsonOf(duplicate)).containsEntry("code", "SITE_CODE_CONFLICT");
		assertThat(siteCount()).as("重复标识没有悄悄多建一个站点").isEqualTo(1);
	}

	@Test
	void listSitesShowsEverySiteWithItsEnabledState() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		postJson("/api/admin/sites", createSiteJson("news", "News Site"));
		postJson("/api/admin/sites", createSiteJson("travel", "Travel Site"));
		patchJson("/api/admin/sites/travel", toggleJson(false));

		HttpResponse<String> listed = get("/api/admin/sites");

		assertThat(listed.statusCode()).isEqualTo(200);
		List<Map<String, Object>> sites = jsonArrayOf(listed);
		assertThat(sites).extracting(row -> row.get("siteCode"))
				.containsExactlyInAnyOrder("news", "travel");
		assertThat(rowFor(sites, "news")).containsEntry("enabled", true);
		assertThat(rowFor(sites, "travel")).containsEntry("enabled", false);
	}

	@Test
	void patchDisablesAndReenablesASite() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		postJson("/api/admin/sites", createSiteJson("news", "News Site"));

		HttpResponse<String> disabled = patchJson("/api/admin/sites/news", toggleJson(false));
		HttpResponse<String> reenabled = patchJson("/api/admin/sites/news", toggleJson(true));

		assertThat(disabled.statusCode()).isEqualTo(200);
		assertThat(jsonOf(disabled)).containsEntry("enabled", false);
		assertThat(reenabled.statusCode()).isEqualTo(200);
		assertThat(jsonOf(reenabled)).containsEntry("enabled", true);
	}

	@Test
	void aSiteIsNeverPhysicallyDeletedThisIssue() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		postJson("/api/admin/sites", createSiteJson("news", "News Site"));

		HttpResponse<String> deletion = delete("/api/admin/sites/news");

		assertThat(deletion.statusCode()).as("本期不提供物理删除端点").isEqualTo(405);
		assertThat(jsonArrayOf(get("/api/admin/sites")))
				.extracting(row -> row.get("siteCode")).contains("news");
	}

	@Test
	void aSiteNeedsBothACodeAndAName() throws IOException, InterruptedException {
		loginAsSuperAdmin();

		HttpResponse<String> noCode = postJson("/api/admin/sites", "{\"siteCode\":\"  \",\"name\":\"X\"}");
		HttpResponse<String> noName = postJson("/api/admin/sites", "{\"siteCode\":\"news\",\"name\":\"\"}");

		assertThat(noCode.statusCode()).isEqualTo(400);
		assertThat(noName.statusCode()).isEqualTo(400);
		assertThat(jsonOf(noCode)).containsEntry("code", "INVALID_SITE_REQUEST");
		assertThat(jsonOf(noName)).containsEntry("code", "INVALID_SITE_REQUEST");
	}

	@Test
	void oversizedSiteCodeOrNameIsRejectedAsA400NotMisreportedAsAConflict()
			throws IOException, InterruptedException {
		loginAsSuperAdmin();
		String tooLongCode = "c".repeat(65);
		String tooLongName = "n".repeat(201);

		HttpResponse<String> longCode = postJson("/api/admin/sites", createSiteJson(tooLongCode, "News"));
		HttpResponse<String> longName = postJson("/api/admin/sites", createSiteJson("news", tooLongName));

		assertThat(longCode.statusCode()).isEqualTo(400);
		assertThat(longName.statusCode()).isEqualTo(400);
		assertThat(jsonOf(longCode)).containsEntry("code", "INVALID_SITE_REQUEST");
		assertThat(jsonOf(longName)).containsEntry("code", "INVALID_SITE_REQUEST");
		assertThat(siteCount()).as("超长输入没有落库").isZero();
	}

	@Test
	void aToggleWithoutAnEnabledFlagIsRejectedWithItsOwnErrorCode() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		postJson("/api/admin/sites", createSiteJson("news", "News Site"));

		HttpResponse<String> toggle = patchJson("/api/admin/sites/news", "{}");

		assertThat(toggle.statusCode()).isEqualTo(400);
		assertThat(jsonOf(toggle)).containsEntry("code", "INVALID_SITE_TOGGLE");
	}

	@Test
	void concurrentDuplicateCreatesNeverLeakA500() throws Exception {
		loginAsSuperAdmin();
		String body = createSiteJson("news", "News Site");
		// 并发工作流显式定义边界、超时、取消与资源清理（AGENTS.md §Concurrency）：
		// 恰好两个虚拟线程，get 有上限，finally 取消未完成任务并关闭执行器。
		var executor = Executors.newVirtualThreadPerTaskExecutor();
		Future<Integer> first = null;
		Future<Integer> second = null;
		try {
			var start = new CountDownLatch(1);
			Callable<Integer> create = () -> {
				start.await();
				return postJson("/api/admin/sites", body).statusCode();
			};
			first = executor.submit(create);
			second = executor.submit(create);
			start.countDown();
			assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
					.as("唯一约束裁定：恰好一个成功、一个 409，绝不出现 500")
					.containsExactlyInAnyOrder(201, 409);
		} finally {
			if (first != null) {
				first.cancel(true);
			}
			if (second != null) {
				second.cancel(true);
			}
			executor.close();
		}
		assertThat(siteCount()).isEqualTo(1);
	}

	@Test
	void patchingAnUnknownSiteReturns404() throws IOException, InterruptedException {
		loginAsSuperAdmin();

		HttpResponse<String> missing = patchJson("/api/admin/sites/ghost", toggleJson(false));

		assertThat(missing.statusCode()).isEqualTo(404);
		assertThat(jsonOf(missing)).containsEntry("code", "SITE_NOT_FOUND");
	}

	/**
	 * 站点内账号不持有平台级权限：建站与停用站点是 SUPER_ADMIN 独占（ADR-0004，验收项 7）。
	 * 但列表只需登录：全量站点清单不含内容，siteCode 本就出现在公开 URL 里，不算越权。
	 * 建号接口属于工单 04，这里直接插一个无平台角色的后台账号做登录前置。
	 */
	@Test
	void aPlainStaffAccountCanListSitesButCannotCreateOrToggleThem() throws IOException, InterruptedException {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
						+ " values (?, ?, true, now())",
				PLAIN_STAFF_USERNAME, passwordHasher.hash(PLAIN_PASSWORD));
		assertThat(postJson("/api/admin/login", loginBody(PLAIN_STAFF_USERNAME, PLAIN_PASSWORD)).statusCode())
				.isEqualTo(200);

		HttpResponse<String> list = get("/api/admin/sites");
		HttpResponse<String> create = postJson("/api/admin/sites", createSiteJson("news", "News Site"));
		HttpResponse<String> toggle = patchJson("/api/admin/sites/news", toggleJson(false));

		assertThat(list.statusCode()).as("列表只需登录，不绑平台权限点").isEqualTo(200);
		assertThat(create.statusCode()).isEqualTo(403);
		assertThat(toggle.statusCode()).isEqualTo(403);
		assertThat(jsonOf(create)).containsEntry("code", "FORBIDDEN");
		assertThat(jsonOf(toggle)).containsEntry("code", "FORBIDDEN");
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private String createSiteJson(String siteCode, String name) {
		return "{\"siteCode\":\"" + siteCode + "\",\"name\":\"" + name + "\"}";
	}

	private String toggleJson(boolean enabled) {
		return "{\"enabled\":" + enabled + "}";
	}

	private Map<String, Object> rowFor(List<Map<String, Object>> sites, String siteCode) {
		return sites.stream().filter(row -> siteCode.equals(row.get("siteCode"))).findFirst().orElseThrow();
	}

	private int siteCount() {
		return jdbc.queryForObject("select count(*) from site", Integer.class);
	}
}
