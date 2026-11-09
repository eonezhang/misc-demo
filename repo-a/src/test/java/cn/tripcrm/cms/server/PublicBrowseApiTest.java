package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.domain.staff.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 12 验收项（HTTP 主接缝）：公开分页列表的字段、筛选与排序白名单，状态参数不生效，
 * 标签聚合页与停用标签，跨站点标识一律 404，配置类缓存按站点隔离且写入即时失效，
 * 以及"详情不进服务端缓存"的阅读计数行为。
 */
class PublicBrowseApiTest extends HttpApiSeamTest {

	private static final String SITE = "browse-news";
	private static final String OTHER_SITE = "browse-other";
	private static final String ADMIN = "browse-admin";
	private static final String EDITOR = "browse-editor";
	private static final String AUDITOR = "browse-auditor";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	@Autowired
	private PasswordHasher passwordHasher;

	// @AfterEach
	void removeBrowseFixtures() {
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
		jdbc.update("delete from staff_account where username like 'browse-%'");
	}

	@Test
	void listsOnlyPublishedContentWithTheFixedFieldsAndAWhitelistedSort() throws Exception {
		createSite(SITE, "Browse Site");
		addMember(SITE, ADMIN, "ADMIN");
		addMember(SITE, EDITOR, "EDITOR");
		addMember(SITE, AUDITOR, "AUDITOR");
		long columnId = createColumn(SITE, "news", "News", true);

		Map<String, Object> alpha = draft("Alpha story", "alpha-story", "Alpha summary", columnId);
		alpha.put("tagNames", List.of("Travel"));
		long alphaId = createDraft(SITE, EDITOR, alpha);
		Map<String, Object> beta = draft("Beta story", "beta-story", "Beta summary", columnId);
		beta.put("accessPolicy", "SUBSCRIBED");
		beta.put("tagNames", List.of("Travel"));
		long betaId = createDraft(SITE, EDITOR, beta);
		long draftId = createDraft(SITE, EDITOR, draft("Gamma draft", "gamma-draft",
				"Still a draft", columnId));

		submitAndApprove(SITE, alphaId);
		submitAndApprove(SITE, betaId);

		HttpResponse<String> page = get(listPath(SITE));
		assertThat(page.statusCode()).isEqualTo(200);
		Map<String, Object> body = jsonOf(page);
		assertThat(body).containsEntry("total", 2).containsEntry("page", 0)
				.containsEntry("size", 20).containsEntry("totalPages", 1);
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
		assertThat(items).extracting(item -> item.get("slug"))
				.containsExactlyInAnyOrder("alpha-story", "beta-story")
				.doesNotContain("gamma-draft");
		Map<String, Object> betaItem = items.stream()
				.filter(item -> "beta-story".equals(item.get("slug"))).findFirst().orElseThrow();
		assertThat(betaItem).containsEntry("title", "Beta story")
				.containsEntry("summary", "Beta summary")
				.containsEntry("columnCode", "news")
				.containsEntry("views", 0)
				.containsEntry("accessPolicy", "SUBSCRIBED")
				.containsEntry("coverMediaUrl", null);
		assertThat(betaItem.get("publishedAt")).isNotNull();
		assertThat(tagsOf(betaItem)).singleElement()
				.satisfies(tag -> assertThat(tag).containsEntry("name", "Travel"));
		assertThat(betaItem.keySet()).contains("slug", "title", "summary", "columnCode", "tags",
				"publishedAt", "views", "accessPolicy", "coverMediaUrl");

		// 列表不接受状态参数：只看得见已上线内容是线上不变式，不是可选过滤项。
		assertThat(jsonOf(get(listPath(SITE) + "?status=WITHDRAWN")))
				.as("status 参数不改变只含已上线内容的事实").containsEntry("total", 2);

		assertThat(jsonOf(get(listPath(SITE) + "?columnCode=news"))).containsEntry("total", 2);
		assertThat(jsonOf(get(listPath(SITE) + "?tagSlug=travel"))).containsEntry("total", 2);
		assertThat(jsonOf(get(listPath(SITE) + "?q=alpha"))).containsEntry("total", 1);

		assertThat(get(listPath(SITE) + "?sort=-views").statusCode()).isEqualTo(200);
		assertThat(get(listPath(SITE) + "?sort=publishedAt").statusCode()).isEqualTo(200);
		HttpResponse<String> badSort = get(listPath(SITE) + "?sort=title");
		assertThat(badSort.statusCode()).as("排序字段白名单之外被拒").isEqualTo(400);
		assertThat(jsonOf(badSort)).containsEntry("code", "INVALID_PUBLIC_QUERY");
		assertThat(get(listPath(SITE) + "?size=51").statusCode()).isEqualTo(400);
		assertThat(get(listPath(SITE) + "?page=-1").statusCode()).isEqualTo(400);
		// 页码与每页条数的乘积按 long 计算：极大页码只是空页，不能因为 int 溢出变成 500。
		assertThat(get(listPath(SITE) + "?page=2000000000&size=50").statusCode()).isEqualTo(200);

		// 分页：size 上限 50 以内正常工作，页码从 0 起。
		Map<String, Object> firstPage = jsonOf(get(listPath(SITE) + "?size=1&page=0"));
		assertThat(firstPage).containsEntry("total", 2).containsEntry("totalPages", 2);
		assertThat((List<?>) firstPage.get("items")).hasSize(1);
		assertThat((List<?>) jsonOf(get(listPath(SITE) + "?size=1&page=1")).get("items")).hasSize(1);
		assertThat(jdbc.queryForObject("select publication_state from article where id = ?", String.class,
				draftId)).isEqualTo("NOT_PUBLISHED");
	}

	@Test
	void columnAndTagPages404ForCrossSiteAndDeactivatedIdentifiers() throws Exception {
		createSite(SITE, "Browse Site");
		addMember(SITE, ADMIN, "ADMIN");
		addMember(SITE, EDITOR, "EDITOR");
		addMember(SITE, AUDITOR, "AUDITOR");
		long columnId = createColumn(SITE, "news", "News", true);
		Map<String, Object> payload = draft("Tagged", "tagged-story", "Tagged summary", columnId);
		payload.put("tagNames", List.of("Travel"));
		long articleId = createDraft(SITE, EDITOR, payload);
		submitAndApprove(SITE, articleId);

		createSite(OTHER_SITE, "Other Site");
		addMember(OTHER_SITE, ADMIN, "ADMIN");
		addMember(OTHER_SITE, EDITOR, "EDITOR");
		addMember(OTHER_SITE, AUDITOR, "AUDITOR");
		long otherColumnId = createColumn(OTHER_SITE, "secret", "Secret", true);
		long otherArticle = createDraft(OTHER_SITE, EDITOR, draft("Other", "other-story",
				"Other summary", otherColumnId));
		submitAndApprove(OTHER_SITE, otherArticle);

		assertThat(jsonOf(get("/api/public/sites/" + SITE + "/tags/travel/articles")))
				.containsEntry("total", 1);
		assertThat(get("/api/public/sites/" + OTHER_SITE + "/tags/travel/articles").statusCode())
				.as("他站标签不可见").isEqualTo(404);
		assertThat(get("/api/public/sites/" + SITE + "/articles?columnCode=secret").statusCode())
				.as("他站栏目不可见").isEqualTo(404);

		// 停用标签：聚合页入口消失，但历史文章仍保留该标签。
		login(SITE, ADMIN);
		Long tagId = jdbc.queryForObject("select id from site_tag where site_id ="
				+ " (select id from site where site_code = ?) and normalized_name = 'travel'",
				Long.class, SITE);
		assertThat(postJson("/api/admin/sites/" + SITE + "/tags/" + tagId + "/deactivate",
				json(Map.of("expectedVersion", 1))).statusCode()).isEqualTo(200);
		assertThat(get("/api/public/sites/" + SITE + "/tags/travel/articles").statusCode())
				.as("停用标签不再产生聚合页入口").isEqualTo(404);
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> items = (List<Map<String, Object>>) jsonOf(get(listPath(SITE)))
				.get("items");
		assertThat(tagsOf(items.get(0))).extracting(tag -> tag.get("name")).contains("Travel");
	}

	@Test
	void configurationCachesAreIsolatedPerSiteAndInvalidatedOnWrite() throws Exception {
		createSite(SITE, "Browse Site");
		addMember(SITE, ADMIN, "ADMIN");
		createSite(OTHER_SITE, "Other Site");
		addMember(OTHER_SITE, ADMIN, "ADMIN");
		createColumn(SITE, "news", "Browse News", true);
		createColumn(OTHER_SITE, "news", "Other News", true);

		login(SITE, ADMIN);
		assertThat(putJson("/api/admin/sites/" + SITE + "/config/siteName",
				json(Map.of("expectedVersion", 0, "value", "Browse Name"))).statusCode()).isEqualTo(200);
		login(OTHER_SITE, ADMIN);
		assertThat(putJson("/api/admin/sites/" + OTHER_SITE + "/config/siteName",
				json(Map.of("expectedVersion", 0, "value", "Other Name"))).statusCode()).isEqualTo(200);

		assertThat(configValue(SITE, "siteName")).isEqualTo("Browse Name");
		assertThat(configValue(OTHER_SITE, "siteName")).isEqualTo("Other Name");
		assertThat(navigationName(SITE)).isEqualTo("Browse News");
		assertThat(navigationName(OTHER_SITE)).isEqualTo("Other News");

		// 写入让本站立即失效，另一站不受影响。
		login(SITE, ADMIN);
		assertThat(putJson("/api/admin/sites/" + SITE + "/config/siteName",
				json(Map.of("expectedVersion", 1, "value", "Browse Renamed"))).statusCode()).isEqualTo(200);
		assertThat(configValue(SITE, "siteName")).isEqualTo("Browse Renamed");
		assertThat(configValue(OTHER_SITE, "siteName")).isEqualTo("Other Name");

		login(SITE, ADMIN);
		Long columnId = jdbc.queryForObject("select id from site_column where site_id ="
				+ " (select id from site where site_code = ?) and column_code = 'news'", Long.class, SITE);
		assertThat(putJson("/api/admin/sites/" + SITE + "/columns/" + columnId,
				json(Map.of("expectedVersion", 1, "code", "news", "name", "Browse Renamed News",
						"sortOrder", 10, "enabled", true))).statusCode()).isEqualTo(200);
		assertThat(navigationName(SITE)).isEqualTo("Browse Renamed News");
		assertThat(navigationName(OTHER_SITE)).isEqualTo("Other News");
	}

	@Test
	void tagCatalogIsIsolatedPerSiteAndInvalidatedWhenTagsChange() throws Exception {
		createSite(SITE, "Browse Site");
		addMember(SITE, ADMIN, "ADMIN");
		addMember(SITE, EDITOR, "EDITOR");
		addMember(SITE, AUDITOR, "AUDITOR");
		long columnId = createColumn(SITE, "news", "News", true);
		Map<String, Object> shared = draft("Shared", "shared-story", "Shared summary", columnId);
		shared.put("tagNames", List.of("Shared"));
		long articleId = createDraft(SITE, EDITOR, shared);
		submitAndApprove(SITE, articleId);

		createSite(OTHER_SITE, "Other Site");
		addMember(OTHER_SITE, ADMIN, "ADMIN");
		addMember(OTHER_SITE, EDITOR, "EDITOR");
		addMember(OTHER_SITE, AUDITOR, "AUDITOR");
		long otherColumn = createColumn(OTHER_SITE, "news", "News", true);
		Map<String, Object> otherShared = draft("Other shared", "other-shared-story",
				"Other summary", otherColumn);
		otherShared.put("tagNames", List.of("Shared"));
		submitAndApprove(OTHER_SITE, createDraft(OTHER_SITE, EDITOR, otherShared));

		assertThat(slugsOfTagPage(SITE, "shared")).containsExactly("shared-story");
		assertThat(slugsOfTagPage(OTHER_SITE, "shared"))
				.as("两站点同名标签的聚合页互不串").containsExactly("other-shared-story");

		// 挂标签时新建的标签立即能产生聚合页（词表缓存写入即失效）。
		Map<String, Object> fresh = draft("Fresh", "fresh-story", "Fresh summary", columnId);
		fresh.put("tagNames", List.of("Fresh"));
		submitAndApprove(SITE, createDraft(SITE, EDITOR, fresh));
		assertThat(slugsOfTagPage(SITE, "fresh")).containsExactly("fresh-story");

		// 改名后旧标识 404、新标识立即生效。
		login(SITE, ADMIN);
		Long tagId = jdbc.queryForObject("select id from site_tag where site_id ="
				+ " (select id from site where site_code = ?) and normalized_name = 'fresh'",
				Long.class, SITE);
		assertThat(putJson("/api/admin/sites/" + SITE + "/tags/" + tagId,
				json(Map.of("expectedVersion", 1, "name", "Renamed"))).statusCode()).isEqualTo(200);
		assertThat(get("/api/public/sites/" + SITE + "/tags/fresh/articles").statusCode()).isEqualTo(404);
		assertThat(slugsOfTagPage(SITE, "renamed")).containsExactly("fresh-story");
	}

	@Test
	void articleDetailIsNeverCachedSoEveryReadCountsOnce() throws Exception {
		createSite(SITE, "Browse Site");
		addMember(SITE, ADMIN, "ADMIN");
		addMember(SITE, EDITOR, "EDITOR");
		addMember(SITE, AUDITOR, "AUDITOR");
		long columnId = createColumn(SITE, "news", "News", true);
		long articleId = createDraft(SITE, EDITOR, draft("Counted", "counted-story", "Summary", columnId));
		submitAndApprove(SITE, articleId);

		assertThat(jsonOf(get("/api/public/sites/" + SITE + "/articles/counted-story")))
				.containsEntry("views", 1);
		assertThat(jsonOf(get("/api/public/sites/" + SITE + "/articles/counted-story")))
				.containsEntry("views", 2);
		assertThat(jsonOf(get(listPath(SITE) + "?q=counted"))).containsEntry("total", 1);
	}

	// ---- helpers ----

	private String listPath(String siteCode) {
		return "/api/public/sites/" + siteCode + "/articles";
	}

	private List<String> slugsOfTagPage(String siteCode, String tagSlug)
			throws IOException, InterruptedException {
		HttpResponse<String> response = get("/api/public/sites/" + siteCode + "/tags/" + tagSlug
				+ "/articles");
		assertThat(response.statusCode()).isEqualTo(200);
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> items = (List<Map<String, Object>>) jsonOf(response).get("items");
		return items.stream().map(item -> (String) item.get("slug")).toList();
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

	private long createColumn(String siteCode, String code, String name, boolean enabled)
			throws IOException, InterruptedException {
		login(siteCode, ADMIN);
		Map<String, Object> payload = Map.of("code", code, "name", name, "sortOrder", 10);
		HttpResponse<String> created = postJson("/api/admin/sites/" + siteCode + "/columns", json(payload));
		assertThat(created.statusCode()).isEqualTo(201);
		long columnId = ((Number) jsonOf(created).get("id")).longValue();
		if (!enabled) {
			assertThat(putJson("/api/admin/sites/" + siteCode + "/columns/" + columnId,
					json(Map.of("expectedVersion", 1, "code", code, "name", name, "sortOrder", 10,
							"enabled", false))).statusCode()).isEqualTo(200);
		}
		return columnId;
	}

	private Map<String, Object> draft(String title, String slug, String summary, long columnId) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("title", title);
		payload.put("slug", slug);
		payload.put("summary", summary);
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

	private void submitAndApprove(String siteCode, long articleId)
			throws IOException, InterruptedException {
		login(siteCode, EDITOR);
		assertThat(postJson("/api/admin/sites/" + siteCode + "/articles/" + articleId + "/submission",
				json(Map.of("expectedVersion", 1))).statusCode()).isEqualTo(200);
		login(siteCode, AUDITOR);
		assertThat(postJson("/api/admin/sites/" + siteCode + "/articles/" + articleId + "/reviews",
				json(Map.of("expectedVersion", 2, "decision", "APPROVE"))).statusCode()).isEqualTo(200);
	}

	private String configValue(String siteCode, String key) throws IOException, InterruptedException {
		@SuppressWarnings("unchecked")
		Map<String, Object> values = (Map<String, Object>) jsonOf(
				get("/api/public/sites/" + siteCode + "/config")).get("values");
		return (String) values.get(key);
	}

	@SuppressWarnings("unchecked")
	private String navigationName(String siteCode) throws IOException, InterruptedException {
		List<Map<String, Object>> nodes = (List<Map<String, Object>>) (List<?>) jsonArrayOf(
				get("/api/public/sites/" + siteCode + "/navigation"));
		return (String) nodes.get(0).get("name");
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> tagsOf(Map<String, Object> item) {
		return (List<Map<String, Object>>) item.get("tags");
	}

	private String json(Map<String, Object> payload) {
		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		}
	}
}
