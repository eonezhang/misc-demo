package cn.tripcrm.cms.server.site;

import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 04：SUPER_ADMIN 把人加入站点并赋角色；站点 ADMIN 只能看与改本站成员，
 * 触达他站成员返回 404；同一账号可在不同站点持有不同角色。
 */
class SiteMembershipApiTest extends HttpApiSeamTest {

	private static final String NEWS = "membership-news";
	private static final String TRAVEL = "membership-travel";
	private static final String EDITOR = "membership-editor";
	private static final String AUDITOR = "membership-auditor";
	private static final String NEWS_ADMIN = "membership-news-admin";
	private static final String PASSWORD = "MemberPassword123";

	@Test
	void theSuperAdminPutsAnAccountIntoASiteAndLaterChangesItsRole()
			throws IOException, InterruptedException {
		createSite(NEWS);
		long accountId = createAccount(EDITOR);

		HttpResponse<String> assigned = assign(NEWS, accountId, "EDITOR");
		assertThat(assigned.statusCode()).isEqualTo(200);
		Map<String, Object> assignedBody = jsonOf(assigned);
		assertThat(((Number) assignedBody.get("staffAccountId")).longValue()).isEqualTo(accountId);
		assertThat(assignedBody)
				.containsEntry("username", EDITOR)
				.containsEntry("role", "EDITOR");
		assertThat(assignedBody.get("joinedAt")).isNotNull();
		assertThat(jdbc.queryForObject("""
				select count(*) from rbac_membership_role assignment
				join rbac_role role on role.id = assignment.role_id
				join site_membership membership on membership.id = assignment.membership_id
				where membership.staff_account_id = ? and role.code = 'EDITOR'
				""", Integer.class, accountId)).isEqualTo(1);

		login(EDITOR);
		assertThat(siteRoleOf(jsonOf(get("/api/admin/me")), NEWS)).containsEntry("role", "EDITOR");

		loginAsSuperAdmin();
		assertThat(assign(NEWS, accountId, "AUDITOR").statusCode()).isEqualTo(200);
		login(EDITOR);
		assertThat(siteRoleOf(jsonOf(get("/api/admin/me")), NEWS)).containsEntry("role", "AUDITOR");
	}

	@Test
	void platformSuperAdminCannotBeAddedAsASiteMember() throws IOException, InterruptedException {
		createSite(NEWS);
		long superAdminId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				BOOTSTRAP_USERNAME);
		assertThat(assign(NEWS, superAdminId, "ADMIN").statusCode()).isEqualTo(403);
		assertThat(jdbc.queryForObject("select count(*) from site_membership where staff_account_id = ?",
				Integer.class, superAdminId)).isZero();
	}

	@Test
	void oneAccountCanHoldDifferentRolesInDifferentSites() throws IOException, InterruptedException {
		createSite(NEWS);
		createSite(TRAVEL);
		long accountId = createAccount(EDITOR);

		assertThat(assign(NEWS, accountId, "EDITOR").statusCode()).isEqualTo(200);
		assertThat(assign(TRAVEL, accountId, "AUDITOR").statusCode()).isEqualTo(200);

		login(EDITOR);
		Map<String, Object> me = jsonOf(get("/api/admin/me"));
		assertThat(siteRoleOf(me, NEWS)).containsEntry("role", "EDITOR");
		assertThat(siteRoleOf(me, TRAVEL)).containsEntry("role", "AUDITOR");
	}

	@Test
	void aSiteAdminCanListAndChangeOnlyItsOwnSiteMembers() throws IOException, InterruptedException {
		createSite(NEWS);
		createSite(TRAVEL);
		long newsAdminId = createAccount(NEWS_ADMIN);
		long editorId = createAccount(EDITOR);
		long travelEditorId = createAccount(AUDITOR);
		assertThat(assign(NEWS, newsAdminId, "ADMIN").statusCode()).isEqualTo(200);
		assertThat(assign(NEWS, editorId, "EDITOR").statusCode()).isEqualTo(200);
		assertThat(assign(TRAVEL, travelEditorId, "EDITOR").statusCode()).isEqualTo(200);

		login(NEWS_ADMIN);
		HttpResponse<String> ownMembers = get("/api/admin/sites/" + NEWS + "/members");
		assertThat(ownMembers.statusCode()).isEqualTo(200);
		List<Map<String, Object>> members = jsonArrayOf(ownMembers);
		assertThat(members).extracting(member -> member.get("username"))
				.containsExactlyInAnyOrder(NEWS_ADMIN, EDITOR);

		assertThat(assign(NEWS, editorId, "AUDITOR").statusCode())
				.as("站点 ADMIN 不能授予自身没有的审核权限")
				.isEqualTo(403);
		assertThat(assign(NEWS, travelEditorId, "EDITOR").statusCode())
				.as("站点 ADMIN 只能调整本站已有成员，不能把别人拉进站点")
				.isEqualTo(403);
		loginAsSuperAdmin();
		assertThat(assign(NEWS, travelEditorId, "EDITOR").statusCode())
				.as("把人加入站点是 SUPER_ADMIN 的权力")
				.isEqualTo(200);
		login(NEWS_ADMIN);
		assertThat(get("/api/admin/sites/" + TRAVEL + "/members").statusCode())
				.as("触达他站成员是 404，不是 403")
				.isEqualTo(404);
		assertThat(assign(TRAVEL, travelEditorId, "AUDITOR").statusCode()).isEqualTo(404);
		assertThat(delete("/api/admin/sites/" + TRAVEL + "/members/" + travelEditorId).statusCode())
				.isEqualTo(404);
	}

	@Test
	void editorsAuditorsAndNonMembersCannotManageMembers() throws IOException, InterruptedException {
		createSite(NEWS);
		long editorId = createAccount(EDITOR);
		assertThat(assign(NEWS, editorId, "EDITOR").statusCode()).isEqualTo(200);

		login(EDITOR);
		assertThat(get("/api/admin/sites/" + NEWS + "/members").statusCode()).isEqualTo(403);
		assertThat(assign(NEWS, editorId, "ADMIN").statusCode()).isEqualTo(403);

		createAccount(AUDITOR);
		login(AUDITOR);
		assertThat(get("/api/admin/sites/" + NEWS + "/members").statusCode())
				.as("不是本站成员：404，不泄露站点存在")
				.isEqualTo(404);
	}

	@Test
	void anUnknownRoleOrAccountIsRejected() throws IOException, InterruptedException {
		createSite(NEWS);
		long accountId = createAccount(EDITOR);

		HttpResponse<String> badRole = assign(NEWS, accountId, "OWNER");
		assertThat(badRole.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(badRole))).containsEntry("role", "UNKNOWN_ROLE");

		HttpResponse<String> missingAccount = assign(NEWS, 9_999_999L, "EDITOR");
		assertThat(missingAccount.statusCode()).isEqualTo(404);
		assertThat(jsonOf(missingAccount)).containsEntry("code", "STAFF_ACCOUNT_NOT_FOUND");
	}

	@Test
	void aMemberCanBeRemovedFromASite() throws IOException, InterruptedException {
		createSite(NEWS);
		long accountId = createAccount(EDITOR);
		assertThat(assign(NEWS, accountId, "EDITOR").statusCode()).isEqualTo(200);

		assertThat(delete("/api/admin/sites/" + NEWS + "/members/" + accountId).statusCode()).isEqualTo(204);
		assertThat(jsonArrayOf(get("/api/admin/sites/" + NEWS + "/members"))).isEmpty();
		assertThat(delete("/api/admin/sites/" + NEWS + "/members/" + accountId).statusCode()).isEqualTo(404);
	}

	private void createSite(String code) throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + code + "\",\"name\":\"" + code + "\"}").statusCode()).isEqualTo(201);
	}

	private long createAccount(String username) throws IOException, InterruptedException {
		loginAsSuperAdmin();
		HttpResponse<String> created = postJson("/api/admin/staff-accounts",
				"{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}");
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("staffAccountId")).longValue();
	}

	private HttpResponse<String> assign(String siteCode, long accountId, String role)
			throws IOException, InterruptedException {
		return postJson("/api/admin/sites/" + siteCode + "/members",
				"{\"staffAccountId\":" + accountId + ",\"role\":\"" + role + "\"}");
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		login(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD);
	}

	private void login(String username) throws IOException, InterruptedException {
		login(username, PASSWORD);
	}

	private void login(String username, String password) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(username, password)).statusCode()).isEqualTo(200);
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> siteRoleOf(Map<String, Object> me, String siteCode) {
		return ((List<Map<String, Object>>) me.get("sites")).stream()
				.filter(site -> siteCode.equals(site.get("siteCode")))
				.findFirst()
				.orElseThrow(() -> new AssertionError("no site " + siteCode + " in " + me));
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> fieldErrorsOf(Map<String, Object> problem) {
		return (Map<String, Object>) problem.get("errors");
	}
}
