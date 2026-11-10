package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 04：全局角色到权限映射可编辑、三个内置角色不可删除，接口鉴权只看 Permission 不看 Role 名；
 * /me 返回账号在所有站点上的角色与权限。
 */
class RolePermissionApiTest extends HttpApiSeamTest {

	private static final String NEWS = "rbac-news";
	private static final String EDITOR_USERNAME = "rbac-editor";
	private static final String SITE_ADMIN_USERNAME = "rbac-site-admin";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	private static final List<String> EDITOR_SEED = List.of(
			"article:create", "article:update", "article:submit", "article:withdrawSubmission",
			"article:readAny", "tag:attach", "media:upload", "media:readAny",
			"revision:readHistory", "reviewRecord:read");
	private static final List<String> AUDITOR_SEED = List.of(
			"article:readAny", "article:approve", "article:reject", "article:withdraw",
			"media:readAny", "revision:readHistory", "reviewRecord:read");
	private static final List<String> ADMIN_SEED = List.of(
			"article:withdraw", "article:delete", "article:readAny", "column:manage",
			"siteConfig:manage", "staffAccount:manage", "tag:rename", "tag:merge",
			"tag:deactivate", "tag:delete", "media:delete", "media:upload", "reviewRecord:read");

	@Autowired
	private PasswordHasher passwordHasher;

	// @AfterEach
	void removeSitesMembersAndAccounts() {
		jdbc.update("delete from site_config_change");
		jdbc.update("delete from site_config_item");
		jdbc.update("delete from site_membership");
		jdbc.update("delete from site where site_code like 'rbac-%'");
		jdbc.update("delete from staff_account where username like 'rbac-%'");
		dropEditorMappingEdits();
	}

	@Test
	void theSeededMappingMatchesTheSpecificationForAllThreeBuiltInRoles() throws IOException, InterruptedException {
		loginAsSuperAdmin();

		Map<String, List<String>> roles = rolesByRole(jsonArrayOf(get("/api/admin/roles")));

		assertThat(roles.keySet()).containsExactlyInAnyOrder("EDITOR", "AUDITOR", "ADMIN");
		assertThat(roles.get("EDITOR")).containsExactlyInAnyOrderElementsOf(EDITOR_SEED);
		assertThat(roles.get("AUDITOR")).containsExactlyInAnyOrderElementsOf(AUDITOR_SEED);
		assertThat(roles.get("ADMIN")).containsExactlyInAnyOrderElementsOf(ADMIN_SEED);
	}

	@Test
	void grantingSiteConfigManageToEditorLetsAnExistingEditorEndpointAcceptIt()
			throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");

		login(EDITOR_USERNAME);
		assertThat(putJson(configPath(NEWS) + "/tagline", updateJson(0, "\"before\""))
				.statusCode()).as("seed EDITOR does not hold siteConfig:manage").isEqualTo(403);

		loginAsSuperAdmin();
		List<String> editorPermissions = new java.util.ArrayList<>(EDITOR_SEED);
		editorPermissions.add("article:approve");
		editorPermissions.add("siteConfig:manage");
		HttpResponse<String> edited = putJson("/api/admin/roles/EDITOR/permissions",
				"{\"permissions\": " + jsonArray(editorPermissions) + "}");
		assertThat(edited.statusCode()).isEqualTo(200);
		assertThat(stringListOf(jsonOf(edited), "permissions"))
				.contains("article:approve", "siteConfig:manage");

		login(EDITOR_USERNAME);
		assertThat(stringListOf(jsonOf(get("/api/admin/me")), "permissions"))
				.as("the platform-level permission list stays platform-only")
				.doesNotContain("siteConfig:manage");
		Map<String, Object> newsRole = siteRoleOf(jsonOf(get("/api/admin/me")), NEWS);
		assertThat(newsRole).containsEntry("role", "EDITOR");
		assertThat(stringListOf(newsRole, "permissions"))
				.as("the edited mapping is visible to the account on its site")
				.contains("article:approve", "siteConfig:manage");

		assertThat(putJson(configPath(NEWS) + "/tagline", updateJson(0, "\"after\""))
				.statusCode()).as("authorization follows Permission, not the role name").isEqualTo(200);

		loginAsSuperAdmin();
		List<Map<String, Object>> events = itemsOf(jsonOf(get("/api/admin/audit-logs?page=0&size=100")));
		Map<String, Object> changed = events.stream()
				.filter(event -> "ROLE_PERMISSIONS_CHANGED".equals(event.get("eventType")))
				.findFirst()
				.orElseThrow(() -> new AssertionError("role mapping edit was not audited: " + events));
		assertThat(changed)
				.containsEntry("actorUsername", BOOTSTRAP_USERNAME)
				.containsEntry("detail", "EDITOR = " + String.join(",", sorted(editorPermissions)));
	}

	@Test
	void aSiteAdminCannotEditTheGlobalRoleMapping() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		addMember(NEWS, SITE_ADMIN_USERNAME, "ADMIN");

		login(SITE_ADMIN_USERNAME);
		HttpResponse<String> attempt = putJson("/api/admin/roles/EDITOR/permissions",
				"{\"permissions\": " + jsonArray(EDITOR_SEED) + "}");

		assertThat(attempt.statusCode()).as("全局映射只属于站点之外的 SUPER_ADMIN").isEqualTo(403);
		assertThat(jsonOf(attempt)).containsEntry("code", "FORBIDDEN");
	}

	@Test
	void builtInRolesCannotBeDeleted() throws IOException, InterruptedException {
		loginAsSuperAdmin();

		assertThat(delete("/api/admin/roles/EDITOR").statusCode())
				.as("三个内置角色没有删除入口")
				.isIn(404, 405);
		assertThat(jdbc.queryForObject("select count(*) from role_permission where role = 'EDITOR'", Integer.class))
				.isGreaterThan(0);
	}

	@Test
	void anUnknownOrPlatformExclusivePermissionIsRejectedWithAFieldLevelError()
			throws IOException, InterruptedException {
		loginAsSuperAdmin();

		HttpResponse<String> unknown = putJson("/api/admin/roles/EDITOR/permissions",
				"{\"permissions\": [\"article:invent\"]}");
		assertThat(unknown.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(unknown))).containsEntry("permissions", "UNKNOWN_PERMISSION");

		HttpResponse<String> platformExclusive = putJson("/api/admin/roles/EDITOR/permissions",
				"{\"permissions\": [\"site:create\"]}");
		assertThat(platformExclusive.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(platformExclusive)))
				.containsEntry("permissions", "PLATFORM_PERMISSION_NOT_GRANTABLE");
	}

	@Test
	void meListsEverySiteWithItsRoleAndPermissions() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		createSite("rbac-travel", "RBAC Travel");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember("rbac-travel", EDITOR_USERNAME, "AUDITOR");

		login(EDITOR_USERNAME);
		Map<String, Object> me = jsonOf(get("/api/admin/me"));

		assertThat(siteRoleOf(me, NEWS)).containsEntry("role", "EDITOR");
		assertThat(siteRoleOf(me, "rbac-travel")).containsEntry("role", "AUDITOR");
		assertThat(stringListOf(siteRoleOf(me, NEWS), "permissions"))
				.containsExactlyInAnyOrderElementsOf(EDITOR_SEED);
		assertThat(stringListOf(siteRoleOf(me, "rbac-travel"), "permissions"))
				.containsExactlyInAnyOrderElementsOf(AUDITOR_SEED);
	}

	private void createSite(String code, String name) throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + code + "\",\"name\":\"" + name + "\"}").statusCode()).isEqualTo(201);
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
	}

	private void addMember(String siteCode, String username, String role) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now()) on conflict (username) do nothing",
				username, passwordHasher.hash(MEMBER_PASSWORD));
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, role, created_at)"
				+ " values (?, ?, ?, now())", siteId, accountId, role);
	}

	private void login(String username) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(username, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private String configPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/config";
	}

	private String updateJson(long expectedVersion, String rawJsonValue) {
		return "{\"expectedVersion\":" + expectedVersion + ",\"value\":" + rawJsonValue + "}";
	}

	private List<String> sorted(List<String> values) {
		return values.stream().sorted().toList();
	}

	private String jsonArray(List<String> values) {
		return values.stream().map(value -> "\"" + value + "\"").collect(java.util.stream.Collectors.joining(",", "[", "]"));
	}

	@SuppressWarnings("unchecked")
	private Map<String, List<String>> rolesByRole(List<Map<String, Object>> roles) {
		Map<String, List<String>> byRole = new java.util.LinkedHashMap<>();
		for (Map<String, Object> role : roles) {
			byRole.put((String) role.get("role"), (List<String>) role.get("permissions"));
		}
		return byRole;
	}

	private Map<String, Object> siteRoleOf(Map<String, Object> me, String siteCode) throws IOException {
		return ((List<Map<String, Object>>) me.get("sites")).stream()
				.filter(site -> siteCode.equals(site.get("siteCode")))
				.findFirst()
				.orElseThrow(() -> new AssertionError("no site " + siteCode + " in " + me));
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> itemsOf(Map<String, Object> page) {
		return (List<Map<String, Object>>) page.get("items");
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> fieldErrorsOf(Map<String, Object> problem) {
		return (Map<String, Object>) problem.get("errors");
	}

	private void dropEditorMappingEdits() {
		jdbc.update("delete from role_permission where role = 'EDITOR'");
		jdbc.update("insert into role_permission (role, permission) values"
				+ " ('EDITOR','article:create'),('EDITOR','article:update'),('EDITOR','article:submit'),"
				+ "('EDITOR','article:withdrawSubmission'),('EDITOR','article:readAny'),('EDITOR','tag:attach'),"
				+ "('EDITOR','media:upload'),('EDITOR','media:readAny'),('EDITOR','revision:readHistory'),"
				+ "('EDITOR','reviewRecord:read')");
	}
}
