package cn.tripcrm.cms.server.column;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 05 验收项：column:manage 矩阵、站点内唯一标识、名称与两层深度、
 * 停用父栏目隐藏子栏目、空栏目物理删除、导航只含启用栏目且按排序、
 * expectedVersion 409、他站成员 404。
 */
class ColumnApiTest extends HttpApiSeamTest {

	private static final String NEWS = "news";
	private static final String TRAVEL = "travel";
	private static final String ADMIN_USERNAME = "column-admin";
	private static final String SECOND_ADMIN_USERNAME = "column-admin-two";
	private static final String EDITOR_USERNAME = "column-editor";
	private static final String AUDITOR_USERNAME = "column-auditor";
	private static final String OUTSIDER_USERNAME = "column-outsider";
	private static final String OTHER_SITE_ADMIN_USERNAME = "column-travel-admin";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	@Autowired
	private PasswordHasher passwordHasher;

	@Test
	void theSiteAdminMaintainsTheTreeAndEditorAndAuditorCanOnlyLook()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(NEWS, AUDITOR_USERNAME, "AUDITOR");

		login(ADMIN_USERNAME);
		HttpResponse<String> root = postJson(adminColumnsPath(NEWS),
				createJson("news", "News", null, 10));
		assertThat(root.statusCode()).isEqualTo(201);
		long rootId = idOf(jsonOf(root));
		assertThat(jsonOf(root))
				.containsEntry("code", "news")
				.containsEntry("name", "News")
				.containsEntry("sortOrder", 10)
				.containsEntry("enabled", true)
				.containsEntry("version", 1);

		HttpResponse<String> child = postJson(adminColumnsPath(NEWS),
				createJson("world", "World", "news", 5));
		assertThat(child.statusCode()).isEqualTo(201);
		assertThat(jsonOf(child)).containsEntry("version", 1);

		Map<String, Object> tree = jsonOf(get(adminColumnsPath(NEWS)));
		List<Map<String, Object>> roots = nodesOf(tree);
		assertThat(roots).hasSize(1);
		assertThat(roots.get(0)).containsEntry("code", "news");
		assertThat(codesOf(childrenOf(roots.get(0)))).containsExactly("world");

		login(EDITOR_USERNAME);
		assertThat(get(adminColumnsPath(NEWS)).statusCode()).as("editor 只读").isEqualTo(200);
		assertThat(postJson(adminColumnsPath(NEWS), createJson("extra", "Extra", null, 1)).statusCode())
				.as("editor 不能创建").isEqualTo(403);
		assertThat(putJson(adminColumnPath(NEWS, rootId), updateJson(1, "news", "News", 10, true))
				.statusCode()).as("editor 不能编辑").isEqualTo(403);
		assertThat(jsonOf(postJson(adminColumnsPath(NEWS), createJson("extra-x", "Extra X", null, 1))))
				.as("403 带统一错误码").containsEntry("code", "FORBIDDEN");

		login(AUDITOR_USERNAME);
		assertThat(get(adminColumnsPath(NEWS)).statusCode()).as("auditor 只读").isEqualTo(200);
		assertThat(delete(adminColumnPath(NEWS, rootId)).statusCode())
				.as("auditor 不能删除").isEqualTo(403);
	}

	@Test
	void columnCodesAreUniqueWithinASiteAndRepeatableAcrossSites()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		createSite(TRAVEL, "Travel Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		addMember(TRAVEL, OTHER_SITE_ADMIN_USERNAME, "ADMIN");

		login(ADMIN_USERNAME);
		assertThat(postJson(adminColumnsPath(NEWS), createJson("tech", "Tech", null, 0))
				.statusCode()).isEqualTo(201);
		HttpResponse<String> duplicate = postJson(adminColumnsPath(NEWS),
				createJson("tech", "Tech Again", null, 0));
		assertThat(duplicate.statusCode()).isEqualTo(409);
		assertThat(jsonOf(duplicate)).containsEntry("code", "COLUMN_CODE_CONFLICT");

		login(OTHER_SITE_ADMIN_USERNAME);
		assertThat(postJson(adminColumnsPath(TRAVEL), createJson("tech", "Tech", null, 0))
				.statusCode()).as("跨站点可重复").isEqualTo(201);
	}

	@Test
	void namesAreBoundedCodesFollowTheSlugRuleAndTheTreeNeverGrowsPastTwoLevels()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		HttpResponse<String> blankName = postJson(adminColumnsPath(NEWS), createJson("news", "   ", null, 0));
		assertThat(blankName.statusCode()).as("空白名称被拒").isEqualTo(400);
		assertThat(jsonOf(blankName)).containsEntry("code", "INVALID_COLUMN_REQUEST");
		assertThat(jsonOf(blankName).get("errors")).isEqualTo(Map.of("name", "NAME_REQUIRED"));

		HttpResponse<String> longName = postJson(adminColumnsPath(NEWS), createJson("news", "N".repeat(51), null, 0));
		assertThat(longName.statusCode()).as("超长名称被拒").isEqualTo(400);
		assertThat(jsonOf(longName).get("errors")).isEqualTo(Map.of("name", "NAME_TOO_LONG"));

		HttpResponse<String> badCode = postJson(adminColumnsPath(NEWS), createJson("AB", "Short", null, 0));
		assertThat(badCode.statusCode()).as("标识不符合 slug 规则被拒").isEqualTo(400);
		assertThat(jsonOf(badCode).get("errors")).isEqualTo(Map.of("code", "CODE_INVALID_FORMAT"));

		HttpResponse<String> blankCode = postJson(adminColumnsPath(NEWS), createJson("   ", "Blank", null, 0));
		assertThat(blankCode.statusCode()).isEqualTo(400);
		assertThat(jsonOf(blankCode).get("errors")).isEqualTo(Map.of("code", "CODE_REQUIRED"));

		assertThat(postJson(adminColumnsPath(NEWS), createJson("news", "News", null, 0))
				.statusCode()).isEqualTo(201);
		assertThat(postJson(adminColumnsPath(NEWS), createJson("local", "Local", "news", 0))
				.statusCode()).isEqualTo(201);

		HttpResponse<String> thirdLevel = postJson(adminColumnsPath(NEWS),
				createJson("city", "City", "local", 0));
		assertThat(thirdLevel.statusCode()).as("第三层被拒并说明原因").isEqualTo(400);
		assertThat(jsonOf(thirdLevel))
				.containsEntry("code", "COLUMN_TREE_TOO_DEEP")
				.containsEntry("maxDepth", 2);
	}

	@Test
	void childrenOfADisabledParentDisappearFromTheNavigation()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);
		postJson(adminColumnsPath(NEWS), createJson("alive", "Alive", null, 0));
		postJson(adminColumnsPath(NEWS), createJson("gone", "Gone", null, 0));
		postJson(adminColumnsPath(NEWS), createJson("hidden-child", "Hidden Child", "gone", 0));
		long goneId = idOf(nodeByCode(jsonOf(get(adminColumnsPath(NEWS))), "gone"));
		assertThat(putJson(adminColumnPath(NEWS, goneId), updateJson(1, "gone", "Gone", 0, false))
				.statusCode()).isEqualTo(200);

		HttpResponse<String> navigation = get(publicNavigationPath(NEWS));

		assertThat(navigation.statusCode()).isEqualTo(200);
		List<Map<String, Object>> nodes = jsonArrayOf(navigation);
		assertThat(codesOf(nodes)).containsExactly("alive")
				.doesNotContain("gone", "hidden-child");
	}

	@Test
	void navigationReturnsOnlyEnabledColumnsOrderedBySortOrder()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);
		postJson(adminColumnsPath(NEWS), createJson("second", "Second", null, 20));
		postJson(adminColumnsPath(NEWS), createJson("disabled", "Disabled", null, 5));
		postJson(adminColumnsPath(NEWS), createJson("first", "First", null, 10));
		postJson(adminColumnsPath(NEWS), createJson("first-b", "First B", "first", 20));
		postJson(adminColumnsPath(NEWS), createJson("first-a", "First A", "first", 10));
		long disabledId = idOf(nodeByCode(jsonOf(get(adminColumnsPath(NEWS))), "disabled"));
		putJson(adminColumnPath(NEWS, disabledId), updateJson(1, "disabled", "Disabled", 5, false));

		List<Map<String, Object>> nodes = jsonArrayOf(get(publicNavigationPath(NEWS)));

		assertThat(codesOf(nodes)).as("启用栏目按排序输出，停用栏目不可见")
				.containsExactly("first", "second");
		assertThat(codesOf(childrenOf(nodes.get(0)))).containsExactly("first-a", "first-b");
	}

	@Test
	void aColumnWithoutArticlesCanBePhysicallyDeletedButAParentWithChildrenCannot()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);
		postJson(adminColumnsPath(NEWS), createJson("parent", "Parent", null, 0));
		postJson(adminColumnsPath(NEWS), createJson("child", "Child", "parent", 0));
		Map<String, Object> tree = jsonOf(get(adminColumnsPath(NEWS)));
		long parentId = idOf(nodeByCode(tree, "parent"));
		long childId = idOf(nodeByCode(tree, "child"));

		HttpResponse<String> deleteParent = delete(adminColumnPath(NEWS, parentId));
		assertThat(deleteParent.statusCode()).as("还有子栏目时删除被拒").isEqualTo(409);
		assertThat(jsonOf(deleteParent)).containsEntry("code", "COLUMN_HAS_CHILDREN");

		assertThat(delete(adminColumnPath(NEWS, childId)).statusCode())
				.as("没有文章与子栏目的栏目可物理删除").isEqualTo(204);
		assertThat(delete(adminColumnPath(NEWS, parentId)).statusCode()).isEqualTo(204);
		assertThat(nodesOf(jsonOf(get(adminColumnsPath(NEWS))))).isEmpty();
	}

	@Test
	void aStaleExpectedVersionReturnsConflictWithTheOtherWritersVersionAndName()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, SECOND_ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);
		long id = idOf(jsonOf(postJson(adminColumnsPath(NEWS), createJson("news", "News", null, 0))));

		assertThat(putJson(adminColumnPath(NEWS, id), updateJson(1, "news", "By Admin", 0, true))
				.statusCode()).isEqualTo(200);

		login(SECOND_ADMIN_USERNAME);
		HttpResponse<String> stale = putJson(adminColumnPath(NEWS, id),
				updateJson(1, "news", "By Second", 0, true));

		assertThat(stale.statusCode()).isEqualTo(409);
		Map<String, Object> problem = jsonOf(stale);
		assertThat(problem).containsEntry("code", "COLUMN_VERSION_CONFLICT");
		assertThat(((Number) problem.get("currentVersion")).longValue()).isEqualTo(2);
		assertThat(problem).containsEntry("lastModifiedBy", ADMIN_USERNAME);
	}

	@Test
	void aMemberOfAnotherSiteAndANonMemberBothGetNotFound() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		createSite(TRAVEL, "Travel Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		addMember(TRAVEL, OTHER_SITE_ADMIN_USERNAME, "ADMIN");
		insertStaffAccount(OUTSIDER_USERNAME);
		login(ADMIN_USERNAME);
		long id = idOf(jsonOf(postJson(adminColumnsPath(NEWS), createJson("news", "News", null, 0))));

		login(OTHER_SITE_ADMIN_USERNAME);
		assertThat(get(adminColumnsPath(NEWS)).statusCode()).isEqualTo(404);
		assertThat(postJson(adminColumnsPath(NEWS), createJson("extra-x", "Extra X", null, 0)).statusCode())
				.isEqualTo(404);
		assertThat(putJson(adminColumnPath(NEWS, id), updateJson(1, "news", "Hacked", 0, true))
				.statusCode()).isEqualTo(404);
		assertThat(delete(adminColumnPath(NEWS, id)).statusCode()).isEqualTo(404);
		assertThat(jsonOf(get(adminColumnsPath(NEWS)))).containsEntry("code", "SITE_NOT_FOUND");

		login(ADMIN_USERNAME);
		assertThat(putJson(adminColumnPath(NEWS, 999999), updateJson(1, "news", "Ghost", 0, true))
				.statusCode()).as("本站不存在的栏目同样 404").isEqualTo(404);
		assertThat(jsonOf(putJson(adminColumnPath(NEWS, 999999),
				updateJson(1, "news", "Ghost", 0, true)))).containsEntry("code", "COLUMN_NOT_FOUND");

		login(OUTSIDER_USERNAME);
		assertThat(get(adminColumnsPath(NEWS)).statusCode()).as("无成员关系一律 404").isEqualTo(404);
	}

	@Test
	void theColumnEndpointsRequireALoginAndAnEmptySiteNavigatesAsAnEmptyTree()
			throws IOException, InterruptedException {
		jdbc.update("insert into site (site_code, name, enabled, created_at) values (?, ?, true, now())",
				NEWS, "News Site");

		assertThat(get(adminColumnsPath(NEWS)).statusCode()).isEqualTo(401);
		assertThat(postJson(adminColumnsPath(NEWS), createJson("news", "News", null, 0))
				.statusCode()).isEqualTo(401);

		HttpResponse<String> navigation = get(publicNavigationPath(NEWS));
		assertThat(navigation.statusCode()).isEqualTo(200);
		assertThat(jsonArrayOf(navigation)).isEmpty();
	}

	@Test
	void anUpdateThatOmitsSortOrderAndEnabledKeepsTheirCurrentValues()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);
		long id = idOf(jsonOf(postJson(adminColumnsPath(NEWS), createJson("news", "News", null, 10))));

		HttpResponse<String> updated = putJson(adminColumnPath(NEWS, id),
				partialUpdateJson(1, "news", "Renamed"));

		assertThat(updated.statusCode()).isEqualTo(200);
		assertThat(jsonOf(updated))
				.as("只改名称：排序与启停保持现值")
				.containsEntry("name", "Renamed")
				.containsEntry("sortOrder", 10)
				.containsEntry("enabled", true)
				.containsEntry("version", 2);
	}

	@Test
	void creatingUnderAnUnknownParentCodeReturnsNotFound() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		HttpResponse<String> orphan = postJson(adminColumnsPath(NEWS),
				createJson("child", "Child", "ghost-parent", 0));

		assertThat(orphan.statusCode()).isEqualTo(404);
		assertThat(jsonOf(orphan)).containsEntry("code", "COLUMN_NOT_FOUND");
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

	private void insertStaffAccount(String username) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now())", username, passwordHasher.hash(MEMBER_PASSWORD));
	}

	private void addMember(String siteCode, String username, String role) {
		insertStaffAccount(username);
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, created_at)"
				+ " values (?, ?, now())", siteId, accountId);
		seedMembershipRole(siteId, accountId, role);
	}

	private void login(String username) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(username, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private String adminColumnsPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/columns";
	}

	private String adminColumnPath(String siteCode, long columnId) {
		return adminColumnsPath(siteCode) + "/" + columnId;
	}

	private String publicNavigationPath(String siteCode) {
		return "/api/public/sites/" + siteCode + "/navigation";
	}

	private String createJson(String code, String name, String parentCode, int sortOrder) {
		String parent = parentCode == null ? "null" : "\"" + parentCode + "\"";
		return "{\"code\":\"" + code + "\",\"name\":\"" + name
				+ "\",\"parentCode\":" + parent + ",\"sortOrder\":" + sortOrder + "}";
	}

	private String updateJson(long expectedVersion, String code, String name, int sortOrder,
			boolean enabled) {
		return "{\"expectedVersion\":" + expectedVersion + ",\"code\":\"" + code + "\",\"name\":\""
				+ name + "\",\"sortOrder\":" + sortOrder + ",\"enabled\":" + enabled + "}";
	}

	private String partialUpdateJson(long expectedVersion, String code, String name) {
		return "{\"expectedVersion\":" + expectedVersion + ",\"code\":\"" + code + "\",\"name\":\""
				+ name + "\"}";
	}

	private long idOf(Map<String, Object> node) {
		return ((Number) node.get("id")).longValue();
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> nodesOf(Map<String, Object> body) {
		return (List<Map<String, Object>>) body.get("items");
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> childrenOf(Map<String, Object> node) {
		return (List<Map<String, Object>>) node.get("children");
	}

	private List<String> codesOf(List<Map<String, Object>> nodes) {
		return nodes.stream().map(node -> (String) node.get("code")).toList();
	}

	private Map<String, Object> nodeByCode(Map<String, Object> tree, String code) {
		return findNode(nodesOf(tree), code).orElseThrow();
	}

	private Optional<Map<String, Object>> findNode(List<Map<String, Object>> nodes, String code) {
		for (Map<String, Object> node : nodes) {
			if (code.equals(node.get("code"))) {
				return Optional.of(node);
			}
			Optional<Map<String, Object>> inChildren = findNode(childrenOf(node), code);
			if (inChildren.isPresent()) {
				return inChildren;
			}
		}
		return Optional.empty();
	}
}
