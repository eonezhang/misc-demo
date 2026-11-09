package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.domain.staff.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 13 验收项（HTTP 主接缝）：版式写入的权限与留痕、三类模块的参数校验、
 * 公开首页的有序模块、撤回文章与停用栏目自动跳过、空模块消失、取数失败降级、
 * 版式缓存的站点隔离与本地失效，以及停用站点整体 404。
 */
class HomepageApiTest extends HttpApiSeamTest {

	private static final String SITE = "home-news";
	private static final String OTHER_SITE = "home-other";
	private static final String ADMIN = "home-admin";
	private static final String EDITOR = "home-editor";
	private static final String AUDITOR = "home-auditor";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	@Autowired
	private PasswordHasher passwordHasher;

	// @AfterEach
	void removeHomepageFixtures() {
		jdbc.update("delete from homepage_layout_change");
		jdbc.update("delete from homepage_layout");
		jdbc.update("delete from published_version");
		jdbc.update("delete from review_record");
		jdbc.update("delete from article_tag");
		jdbc.update("delete from article_revision");
		jdbc.update("delete from article");
		jdbc.update("delete from site_tag");
		jdbc.update("delete from site_config_change");
		jdbc.update("delete from site_config_item");
		jdbc.update("delete from site_column");
		jdbc.update("delete from media_asset");
		jdbc.update("delete from site_membership");
		jdbc.update("delete from site");
		jdbc.update("delete from staff_account where username like 'home-%'");
	}

	@Test
	void adminsOwnTheLayoutWhileEditorAndAuditorCanOnlyReadIt() throws Exception {
		createSite(SITE, "Homepage Site");
		addMember(SITE, ADMIN, "ADMIN");
		addMember(SITE, EDITOR, "EDITOR");
		addMember(SITE, AUDITOR, "AUDITOR");
		long columnId = createColumn(SITE, "news", "News");
		long articleId = createDraft(SITE, EDITOR, draft("Lead", "lead-story", columnId));
		submitAndApprove(articleId);

		String path = "/api/admin/sites/" + SITE + "/homepage";
		String layout = layout(0, List.of(Map.of("type", "LATEST", "size", 3)));
		login(SITE, EDITOR);
		assertThat(putJson(path, layout).statusCode()).as("EDITOR 只读").isEqualTo(403);
		assertThat(get(path).statusCode()).isEqualTo(200);
		assertThat(jsonOf(get(path))).containsEntry("version", 0);
		login(SITE, AUDITOR);
		assertThat(putJson(path, layout).statusCode()).as("AUDITOR 只读").isEqualTo(403);

		login(SITE, ADMIN);
		HttpResponse<String> saved = putJson(path, layout);
		assertThat(saved.statusCode()).isEqualTo(200);
		assertThat(jsonOf(saved)).containsEntry("version", 1);
		assertThat(jsonArrayOfOf(jsonOf(saved), "modules")).singleElement()
				.satisfies(module -> assertThat(module).containsEntry("type", "LATEST")
						.containsEntry("size", 3));

		HttpResponse<String> stale = putJson(path, layout);
		assertThat(stale.statusCode()).as("版本落后即 409").isEqualTo(409);
		assertThat(jsonOf(stale)).containsEntry("code", "HOMEPAGE_VERSION_CONFLICT")
				.containsEntry("currentVersion", 1);
		assertThat(jdbc.queryForObject("select count(*) from homepage_layout_change where site_id ="
				+ " (select id from site where site_code = ?)", Integer.class, SITE))
				.as("每次成功写入都留痕").isEqualTo(1);
	}

	@Test
	void rejectsUnknownTypesOutOfRangeSizesAndDanglingReferences() throws Exception {
		createSite(SITE, "Homepage Site");
		addMember(SITE, ADMIN, "ADMIN");
		createColumn(SITE, "news", "News");

		String path = "/api/admin/sites/" + SITE + "/homepage";
		login(SITE, ADMIN);
		assertRejected(path, layout(0, List.of(Map.of("type", "TAG", "size", 3))), "MODULE_TYPE_NOT_SUPPORTED");
		assertRejected(path, layout(0, List.of(Map.of("type", "LATEST", "size", 0))), "SIZE_OUT_OF_RANGE");
		assertRejected(path, layout(0, List.of(Map.of("type", "LATEST", "size", 21))), "SIZE_OUT_OF_RANGE");
		assertRejected(path, layout(0, List.of(Map.of("type", "COLUMN", "columnCode", "missing", "size", 3))),
				"COLUMN_NOT_FOUND");
		assertRejected(path, layout(0, List.of(Map.of("type", "FEATURED",
				"articles", List.of(Map.of("articleId", 999999, "banner", true))))), "ARTICLE_NOT_FOUND");
	}

	@Test
	void rendersModulesInOrderAndSkipsWithdrawnArticlesAndDisabledColumns() throws Exception {
		createSite(SITE, "Homepage Site");
		addMember(SITE, ADMIN, "ADMIN");
		addMember(SITE, EDITOR, "EDITOR");
		addMember(SITE, AUDITOR, "AUDITOR");
		long news = createColumn(SITE, "news", "News");
		long other = createColumn(SITE, "other", "Other");
		long child = createChildColumn(SITE, "news-child", "News Child", "news");
		long a1 = createDraft(SITE, EDITOR, draft("Alpha", "hp-alpha", news));
		long a2 = createDraft(SITE, EDITOR, draft("Beta", "hp-beta", news));
		long a3 = createDraft(SITE, EDITOR, draft("Gamma", "hp-gamma", other));
		long a4 = createDraft(SITE, EDITOR, draft("Delta", "hp-delta", child));
		for (long id : new long[] { a1, a2, a3, a4 }) {
			submitAndApprove(id);
		}

		login(SITE, ADMIN);
		List<Map<String, Object>> modules = new ArrayList<>();
		modules.add(Map.of("type", "LATEST", "size", 3));
		modules.add(Map.of("type", "COLUMN", "columnCode", "news", "size", 5, "includeChildren", true));
		modules.add(Map.of("type", "COLUMN", "columnCode", "other", "size", 5));
		modules.add(Map.of("type", "FEATURED", "articles", List.of(
				Map.of("articleId", a3, "banner", true),
				Map.of("articleId", a1, "banner", false))));
		assertThat(putJson("/api/admin/sites/" + SITE + "/homepage", layout(0, modules)).statusCode())
				.isEqualTo(200);

		Map<String, Object> homepage = jsonOf(get(homepagePath(SITE)));
		assertThat(moduleTypes(homepage)).containsExactly("LATEST", "COLUMN", "COLUMN", "FEATURED");
		assertThat(slugsOf(moduleAt(homepage, 0))).hasSize(3).contains("hp-gamma");
		assertThat(slugsOf(moduleAt(homepage, 1))).as("指定栏目含子栏目")
				.containsExactlyInAnyOrder("hp-alpha", "hp-beta", "hp-delta");
		assertThat(slugsOf(moduleAt(homepage, 2))).containsExactly("hp-gamma");
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> featuredItems = (List<Map<String, Object>>) moduleAt(homepage, 3)
				.get("items");
		assertThat(featuredItems).extracting(item -> item.get("slug"))
				.as("精选保持人工顺序").containsExactly("hp-gamma", "hp-alpha");
		assertThat(featuredItems.get(0)).containsEntry("banner", true);
		assertThat(featuredItems.get(1)).doesNotContainKey("banner");
		assertThat(featuredBanner(moduleAt(homepage, 1))).as("非精选模块不出现横幅位").isNull();

		// 撤回一篇文章：列表、栏目模块与精选都自动跳过它，其余项照常返回。
		login(SITE, AUDITOR);
		assertThat(postJson("/api/admin/sites/" + SITE + "/articles/" + a1 + "/withdrawal",
				json(Map.of("expectedVersion", 3, "reason", "Retracted for the test"))).statusCode())
				.isEqualTo(200);
		Map<String, Object> afterWithdraw = jsonOf(get(homepagePath(SITE)));
		assertThat(slugsOf(moduleAt(afterWithdraw, 0))).doesNotContain("hp-alpha");
		assertThat(slugsOf(moduleAt(afterWithdraw, 1))).doesNotContain("hp-alpha");
		assertThat(slugsOf(moduleAt(afterWithdraw, 3))).containsExactly("hp-gamma");
		assertThat(featuredBanner(moduleAt(afterWithdraw, 3))).isEqualTo(true);

		// 停用一个栏目：它的模块整块消失，但该栏目下的文章仍可通过其他模块出现。
		login(SITE, ADMIN);
		assertThat(putJson("/api/admin/sites/" + SITE + "/columns/" + other,
				json(Map.of("expectedVersion", 1, "code", "other", "name", "Other", "sortOrder", 10,
						"enabled", false))).statusCode()).isEqualTo(200);
		Map<String, Object> afterDisable = jsonOf(get(homepagePath(SITE)));
		assertThat(moduleTypes(afterDisable)).containsExactly("LATEST", "COLUMN", "FEATURED");
		assertThat(slugsOf(moduleAt(afterDisable, 0))).contains("hp-gamma");

		// 精选里只剩下被撤回的文章时，整个模块不出现在响应里。
		login(SITE, ADMIN);
		List<Map<String, Object>> onlyWithdrawn = List.of(Map.of("type", "FEATURED", "articles",
				List.of(Map.of("articleId", a1, "banner", true))));
		assertThat(putJson("/api/admin/sites/" + SITE + "/homepage", layout(1, onlyWithdrawn)).statusCode())
				.isEqualTo(200);
		assertThat(moduleTypes(jsonOf(get(homepagePath(SITE))))).isEmpty();
	}

	@Test
	void layoutsAreCachedPerSiteInvalidatedOnWriteAndSkippedWhenAModuleFails() throws Exception {
		createSite(SITE, "Homepage Site");
		addMember(SITE, ADMIN, "ADMIN");
		addMember(SITE, EDITOR, "EDITOR");
		addMember(SITE, AUDITOR, "AUDITOR");
		long news = createColumn(SITE, "news", "News");
		long spare = createColumn(SITE, "spare", "Spare");
		long articleId = createDraft(SITE, EDITOR, draft("Solo", "hp-solo", news));
		submitAndApprove(articleId);

		createSite(OTHER_SITE, "Other Homepage");
		addMember(OTHER_SITE, ADMIN, "ADMIN");
		addMember(OTHER_SITE, EDITOR, "EDITOR");
		addMember(OTHER_SITE, AUDITOR, "AUDITOR");
		long otherNews = createColumn(OTHER_SITE, "news", "Other News");
		long otherArticle = createDraft(OTHER_SITE, EDITOR, draft("Other", "hp-other", otherNews));
		submitAndApprove(OTHER_SITE, otherArticle);

		login(SITE, ADMIN);
		assertThat(putJson("/api/admin/sites/" + SITE + "/homepage", layout(0, List.of(
				Map.of("type", "LATEST", "size", 5)))).statusCode()).isEqualTo(200);
		login(OTHER_SITE, ADMIN);
		assertThat(putJson("/api/admin/sites/" + OTHER_SITE + "/homepage", layout(0, List.of(
				Map.of("type", "COLUMN", "columnCode", "news", "size", 5)))).statusCode())
				.isEqualTo(200);

		assertThat(slugsOf(moduleAt(jsonOf(get(homepagePath(SITE))), 0))).containsExactly("hp-solo");
		assertThat(slugsOf(moduleAt(jsonOf(get(homepagePath(OTHER_SITE))), 0)))
				.containsExactly("hp-other");

		// 改写本站版式后立即生效，另一站不受影响（缓存 key 含站点）。
		login(SITE, ADMIN);
		assertThat(putJson("/api/admin/sites/" + SITE + "/homepage", layout(1, List.of(
				Map.of("type", "COLUMN", "columnCode", "news", "size", 1)))).statusCode()).isEqualTo(200);
		Map<String, Object> updated = jsonOf(get(homepagePath(SITE)));
		assertThat(moduleTypes(updated)).containsExactly("COLUMN");
		assertThat(slugsOf(moduleAt(updated, 0))).containsExactly("hp-solo");
		assertThat(moduleTypes(jsonOf(get(homepagePath(OTHER_SITE))))).containsExactly("COLUMN");

		// 布局里引用的空栏目后来被删掉：该模块降级为跳过，整页仍正常返回。
		login(SITE, ADMIN);
		assertThat(putJson("/api/admin/sites/" + SITE + "/homepage", layout(2, List.of(
				Map.of("type", "COLUMN", "columnCode", "spare", "size", 5),
				Map.of("type", "LATEST", "size", 5)))).statusCode()).isEqualTo(200);
		assertThat(jsonOf(get(homepagePath(SITE)))).isNotNull();
		jdbc.update("delete from site_column where id = ?", spare);
		HttpResponse<String> degraded = get(homepagePath(SITE));
		assertThat(degraded.statusCode()).as("单模块失败不使整页失败").isEqualTo(200);
		assertThat(moduleTypes(jsonOf(degraded))).containsExactly("LATEST");

		// 停用站点后首页接口 404。
		loginAsSuperAdmin();
		assertThat(patchJson("/api/admin/sites/" + SITE, "{\"enabled\":false}").statusCode())
				.isEqualTo(200);
		assertThat(get(homepagePath(SITE)).statusCode()).isEqualTo(404);
		assertThat(jsonOf(get(homepagePath(SITE)))).containsEntry("code", "SITE_NOT_FOUND");
	}

	// ---- helpers ----

	private void assertRejected(String path, String body, String code) throws Exception {
		HttpResponse<String> response = putJson(path, body);
		assertThat(response.statusCode()).as(code).isEqualTo(400);
		assertThat(jsonOf(response).get("errors").toString()).contains(code);
	}

	private String homepagePath(String siteCode) {
		return "/api/public/sites/" + siteCode + "/homepage";
	}

	private String layout(long expectedVersion, List<Map<String, Object>> modules) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("expectedVersion", expectedVersion);
		payload.put("modules", modules);
		return json(payload);
	}

	@SuppressWarnings("unchecked")
	private List<String> moduleTypes(Map<String, Object> homepage) {
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> modules = (List<Map<String, Object>>) homepage.get("modules");
		return modules.stream().map(module -> (String) module.get("type")).toList();
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> moduleAt(Map<String, Object> homepage, int index) {
		return ((List<Map<String, Object>>) homepage.get("modules")).get(index);
	}

	@SuppressWarnings("unchecked")
	private List<String> slugsOf(Map<String, Object> module) {
		return ((List<Map<String, Object>>) module.get("items")).stream()
				.map(item -> (String) item.get("slug")).toList();
	}

	@SuppressWarnings("unchecked")
	private Boolean featuredBanner(Map<String, Object> module) {
		List<Map<String, Object>> items = (List<Map<String, Object>>) module.get("items");
		return (Boolean) items.get(0).get("banner");
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> jsonArrayOfOf(Map<String, Object> body, String field) {
		return (List<Map<String, Object>>) body.get(field);
	}

	private void createSite(String code, String name) throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(postJson("/api/admin/sites", json(Map.of("siteCode", code, "name", name)))
				.statusCode()).isEqualTo(201);
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
	}

	private void addMember(String siteCode, String username, String role) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now()) on conflict (username) do nothing", username,
				passwordHasher.hash(MEMBER_PASSWORD));
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, role, created_at)"
				+ " values (?, ?, ?, now())", siteId, accountId, role);
	}

	private void login(String siteCode, String username) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(username, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private long createColumn(String siteCode, String code, String name)
			throws IOException, InterruptedException {
		login(siteCode, ADMIN);
		HttpResponse<String> created = postJson("/api/admin/sites/" + siteCode + "/columns",
				json(Map.of("code", code, "name", name, "sortOrder", 10)));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private long createChildColumn(String siteCode, String code, String name, String parentCode)
			throws IOException, InterruptedException {
		login(siteCode, ADMIN);
		HttpResponse<String> created = postJson("/api/admin/sites/" + siteCode + "/columns",
				json(Map.of("code", code, "name", name, "parentCode", parentCode, "sortOrder", 10)));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private Map<String, Object> draft(String title, String slug, long columnId) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("title", title);
		payload.put("slug", slug);
		payload.put("summary", title + " summary");
		payload.put("columnId", columnId);
		payload.put("bodyMarkdown", "Body of " + title);
		payload.put("accessPolicy", "FREE");
		return payload;
	}

	private long createDraft(String siteCode, String username, Map<String, Object> payload)
			throws IOException, InterruptedException {
		login(siteCode, username);
		HttpResponse<String> created = postJson("/api/admin/sites/" + siteCode + "/articles",
				json(payload));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private void submitAndApprove(long articleId) throws IOException, InterruptedException {
		submitAndApprove(SITE, articleId);
	}

	private void submitAndApprove(String siteCode, long articleId)
			throws IOException, InterruptedException {
		login(siteCode, EDITOR);
		assertThat(postJson("/api/admin/sites/" + siteCode + "/articles/" + articleId + "/submission",
				json(Map.of("expectedVersion", 1))).statusCode()).isEqualTo(200);
		login(siteCode, AUDITOR);
		assertThat(postJson("/api/admin/sites/" + siteCode + "/articles/" + articleId + "/reviews",
				json(Map.of("expectedVersion", 2, "decision", "APPROVE"))).statusCode()).isEqualTo(200);
	}

	private String json(Map<String, Object> payload) {
		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		}
	}
}
