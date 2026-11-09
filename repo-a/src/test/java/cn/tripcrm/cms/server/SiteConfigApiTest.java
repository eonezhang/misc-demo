package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.domain.staff.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 03 验收项 1–8：
 * 站点配置的读写、站点内角色矩阵、两个地址键与三个数值/时区键的校验、
 * 只增不改的变更留痕、expectedVersion 冲突、运维参数不可配、公开读接口的"是否已配置"。
 */
class SiteConfigApiTest extends HttpApiSeamTest {

	private static final String NEWS = "news";
	private static final String TRAVEL = "travel";
	private static final String ADMIN_USERNAME = "config-admin";
	private static final String EDITOR_USERNAME = "config-editor";
	private static final String AUDITOR_USERNAME = "config-auditor";
	private static final String OUTSIDER_USERNAME = "config-outsider";
	private static final String OTHER_SITE_ADMIN_USERNAME = "config-travel-admin";
	private static final String SECOND_ADMIN_USERNAME = "config-admin-two";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	private static final Set<String> TWELVE_KEYS = Set.of(
			"siteName", "tagline", "logoMediaId", "icpNumber", "contactEmail", "footerText",
			"defaultKeywords", "timezone", "maxTagsPerArticle", "summaryMaxLength",
			"mediaAccessPrefix", "sitePublicBaseUrl");

	@Autowired
	private PasswordHasher passwordHasher;

	// @AfterEach
	void removeSitesMembersAndConfig() {
		jdbc.update("delete from site_config_change");
		jdbc.update("delete from site_config_item");
		jdbc.update("delete from site_membership");
		jdbc.update("delete from site");
		jdbc.update("delete from staff_account where username like 'config-%'");
	}

	@Test
	void allTwelveKeysAreOptionalAndReadAsNullOrEmptyOnThePublicEndpoint()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");

		HttpResponse<String> publicConfig = get(publicConfigPath(NEWS));

		assertThat(publicConfig.statusCode()).isEqualTo(200);
		Map<String, Object> body = jsonOf(publicConfig);
		assertThat(body).containsEntry("siteCode", NEWS);
		assertThat(valuesOf(body)).containsOnlyKeys(TWELVE_KEYS);
		assertThat(configuredOf(body)).containsOnlyKeys(TWELVE_KEYS);
		assertThat(valuesOf(body))
				.as("缺失的键表现为 null 或空集合，而不是报错")
				.containsEntry("siteName", null)
				.containsEntry("tagline", null)
				.containsEntry("timezone", null)
				.containsEntry("maxTagsPerArticle", null)
				.containsEntry("defaultKeywords", List.of());
		assertThat(configuredOf(body).values()).as("建站时十二个键全部未配置").containsOnly(false);
	}

	@Test
	void theSiteAdminWritesAndThePublicEndpointSeesTheChangeImmediately()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		Map<String, Object> before = itemOf(jsonOf(get(adminConfigPath(NEWS))), "siteName");
		assertThat(before).containsEntry("configured", false).containsEntry("version", 0);

		HttpResponse<String> written = putJson(adminConfigPath(NEWS) + "/siteName",
				updateJson(0, "\"News Site\""));
		assertThat(written.statusCode()).isEqualTo(200);
		assertThat(jsonOf(written))
				.containsEntry("key", "siteName")
				.containsEntry("value", "News Site")
				.containsEntry("configured", true)
				.containsEntry("version", 1);

		Map<String, Object> after = itemOf(jsonOf(get(adminConfigPath(NEWS))), "siteName");
		assertThat(after).containsEntry("value", "News Site").containsEntry("version", 1);

		Map<String, Object> publicBody = jsonOf(get(publicConfigPath(NEWS)));
		assertThat(valuesOf(publicBody)).containsEntry("siteName", "News Site");
		assertThat(configuredOf(publicBody)).containsEntry("siteName", true);
	}

	@Test
	void editorsAndAuditorsCanReadButNotWrite() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(NEWS, AUDITOR_USERNAME, "AUDITOR");

		login(EDITOR_USERNAME);
		assertThat(get(adminConfigPath(NEWS)).statusCode()).as("editor 只读").isEqualTo(200);
		HttpResponse<String> editorWrite = putJson(adminConfigPath(NEWS) + "/tagline",
				updateJson(0, "\"from editor\""));
		assertThat(editorWrite.statusCode()).isEqualTo(403);
		assertThat(jsonOf(editorWrite)).containsEntry("code", "FORBIDDEN");

		login(AUDITOR_USERNAME);
		assertThat(get(adminConfigPath(NEWS)).statusCode()).as("auditor 只读").isEqualTo(200);
		HttpResponse<String> auditorWrite = putJson(adminConfigPath(NEWS) + "/tagline",
				updateJson(0, "\"from auditor\""));
		assertThat(auditorWrite.statusCode()).isEqualTo(403);
	}

	@Test
	void aMemberOfAnotherSiteAndANonMemberBothGetNotFound() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		createSite(TRAVEL, "Travel Site");
		addMember(TRAVEL, OTHER_SITE_ADMIN_USERNAME, "ADMIN");
		insertStaffAccount(OUTSIDER_USERNAME);

		login(OTHER_SITE_ADMIN_USERNAME);
		HttpResponse<String> otherSiteRead = get(adminConfigPath(NEWS));
		HttpResponse<String> otherSiteWrite = putJson(adminConfigPath(NEWS) + "/tagline",
				updateJson(0, "\"trip\""));
		assertThat(otherSiteRead.statusCode()).isEqualTo(404);
		assertThat(otherSiteWrite.statusCode()).isEqualTo(404);
		assertThat(jsonOf(otherSiteRead)).containsEntry("code", "SITE_NOT_FOUND");

		login(OUTSIDER_USERNAME);
		assertThat(get(adminConfigPath(NEWS)).statusCode()).as("没有成员关系一律 404").isEqualTo(404);
		assertThat(get(adminConfigPath("ghost")).statusCode()).as("站点不存在同样 404").isEqualTo(404);
	}

	@Test
	void configurationIsScopedToItsOwnSite() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		createSite(TRAVEL, "Travel Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);
		assertThat(putJson(adminConfigPath(NEWS) + "/siteName", updateJson(0, "\"News\""))
				.statusCode()).isEqualTo(200);

		Map<String, Object> travel = jsonOf(get(publicConfigPath(TRAVEL)));

		assertThat(valuesOf(travel)).containsEntry("siteName", null);
		assertThat(configuredOf(travel)).containsEntry("siteName", false);
	}

	@Test
	void theTwoAddressKeysMustBeHttpsAndMustNotEndWithASlash() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		HttpResponse<String> notHttps = putJson(adminConfigPath(NEWS) + "/mediaAccessPrefix",
				updateJson(0, "\"http://cdn.example.com\""));
		assertThat(notHttps.statusCode()).isEqualTo(400);
		assertThat(jsonOf(notHttps)).containsEntry("code", "INVALID_SITE_CONFIG");
		assertThat(fieldErrorsOf(jsonOf(notHttps)))
				.containsEntry("mediaAccessPrefix", "URL_MUST_USE_HTTPS");

		HttpResponse<String> trailingSlash = putJson(adminConfigPath(NEWS) + "/sitePublicBaseUrl",
				updateJson(0, "\"https://news.example.com/\""));
		assertThat(trailingSlash.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(trailingSlash)))
				.containsEntry("sitePublicBaseUrl", "URL_MUST_NOT_END_WITH_SLASH");

		HttpResponse<String> valid = putJson(adminConfigPath(NEWS) + "/mediaAccessPrefix",
				updateJson(0, "\"https://cdn.example.com/media\""));
		assertThat(valid.statusCode()).isEqualTo(200);
		assertThat(itemVersionOf(get(adminConfigPath(NEWS)), "mediaAccessPrefix"))
				.as("被拒绝的保存不推进版本").isEqualTo(1);
	}

	@Test
	void anAddressKeyCannotCarryCharactersThatBreakOutOfAnHtmlAttribute()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		String malicious = "https://cdn.example/\" onerror=\"alert(1)";
		String rawJsonValue = "\"" + malicious.replace("\"", "\\\"") + "\"";
		HttpResponse<String> injected = putJson(adminConfigPath(NEWS) + "/mediaAccessPrefix",
				updateJson(0, rawJsonValue));
		assertThat(injected.statusCode()).isEqualTo(400);
		assertThat(jsonOf(injected)).containsEntry("code", "INVALID_SITE_CONFIG");
		assertThat(fieldErrorsOf(jsonOf(injected)))
				.containsEntry("mediaAccessPrefix", "URL_CONTAINS_UNSAFE_CHARACTER");
		assertThat(configuredOf(jsonOf(get(publicConfigPath(NEWS)))).get("mediaAccessPrefix"))
				.as("被拒绝的媒体前缀不入库，前台也就拼不出可注入的地址").isEqualTo(false);
	}

	@Test
	void tagLimitSummaryLimitAndTimezoneAreValidated() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		assertThat(fieldErrorOf(putJson(adminConfigPath(NEWS) + "/maxTagsPerArticle",
				updateJson(0, "4")), "maxTagsPerArticle")).isEqualTo("TAG_LIMIT_OUT_OF_RANGE");
		assertThat(fieldErrorOf(putJson(adminConfigPath(NEWS) + "/maxTagsPerArticle",
				updateJson(0, "11")), "maxTagsPerArticle")).isEqualTo("TAG_LIMIT_OUT_OF_RANGE");
		assertThat(putJson(adminConfigPath(NEWS) + "/maxTagsPerArticle",
				updateJson(0, "5")).statusCode()).isEqualTo(200);

		assertThat(fieldErrorOf(putJson(adminConfigPath(NEWS) + "/summaryMaxLength",
				updateJson(0, "0")), "summaryMaxLength")).isEqualTo("SUMMARY_LIMIT_NOT_POSITIVE");
		assertThat(fieldErrorOf(putJson(adminConfigPath(NEWS) + "/summaryMaxLength",
				updateJson(0, "-5")), "summaryMaxLength")).isEqualTo("SUMMARY_LIMIT_NOT_POSITIVE");
		assertThat(putJson(adminConfigPath(NEWS) + "/summaryMaxLength",
				updateJson(0, "1")).statusCode()).isEqualTo(200);

		assertThat(fieldErrorOf(putJson(adminConfigPath(NEWS) + "/timezone",
				updateJson(0, "\"Mars/Olympus\"")), "timezone")).isEqualTo("UNKNOWN_TIMEZONE");
		assertThat(putJson(adminConfigPath(NEWS) + "/timezone",
				updateJson(0, "\"Asia/Shanghai\"")).statusCode()).isEqualTo(200);
	}

	@Test
	void aValueOfTheWrongJsonTypeIsRejectedWithAFieldLevelCode() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		HttpResponse<String> wrongNumber = putJson(adminConfigPath(NEWS) + "/maxTagsPerArticle",
				updateJson(0, "\"10\""));
		HttpResponse<String> wrongList = putJson(adminConfigPath(NEWS) + "/defaultKeywords",
				updateJson(0, "\"travel, tips\""));

		assertThat(wrongNumber.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(wrongNumber)))
				.containsEntry("maxTagsPerArticle", "VALUE_TYPE_MISMATCH");
		assertThat(wrongList.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(wrongList)))
				.containsEntry("defaultKeywords", "VALUE_TYPE_MISMATCH");
	}

	@Test
	void siteNameCannotBeBlankWhenWritten() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		HttpResponse<String> blank = putJson(adminConfigPath(NEWS) + "/siteName", updateJson(0, "\"   \""));

		assertThat(blank.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(blank))).containsEntry("siteName", "VALUE_REQUIRED");
	}

	@Test
	void everyWriteAppendsAnAppendOnlyChangeRecord() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		assertThat(putJson(adminConfigPath(NEWS) + "/tagline", updateJson(0, "\"one\""))
				.statusCode()).isEqualTo(200);
		assertThat(putJson(adminConfigPath(NEWS) + "/tagline", updateJson(1, "\"two\""))
				.statusCode()).isEqualTo(200);

		Map<String, Object> history = jsonOf(get(changesPath(NEWS)));
		List<Map<String, Object>> changes = itemsOf(history);

		assertThat(changes).hasSize(2);
		assertThat(((Number) history.get("total")).longValue()).isEqualTo(2);
		assertThat(((Number) history.get("page")).intValue()).isZero();
		assertThat(((Number) history.get("totalPages")).intValue()).isEqualTo(1);
		assertThat(changes.get(0))
				.as("最新一条排前面，旧值与新值都在")
				.containsEntry("key", "tagline")
				.containsEntry("oldValue", "one")
				.containsEntry("newValue", "two")
				.containsEntry("changedBy", ADMIN_USERNAME);
		assertThat(changes.get(0).get("changedAt")).isNotNull();
		assertThat(changes.get(1))
				.containsEntry("oldValue", null)
				.containsEntry("newValue", "one");

		assertThat(putJson(changesPath(NEWS), "{}").statusCode())
				.as("留痕不支持修改").isEqualTo(405);
		assertThat(delete(changesPath(NEWS)).statusCode())
				.as("留痕不支持删除").isEqualTo(405);
		assertThat(jdbc.queryForObject("select count(*) from site_config_change", Integer.class)).isEqualTo(2);
	}

	@Test
	void aStaleExpectedVersionReturnsConflictWithTheOtherWritersVersionAndName()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, SECOND_ADMIN_USERNAME, "ADMIN");

		login(ADMIN_USERNAME);
		assertThat(putJson(adminConfigPath(NEWS) + "/footerText", updateJson(0, "\"by admin\""))
				.statusCode()).isEqualTo(200);

		login(SECOND_ADMIN_USERNAME);
		HttpResponse<String> stale = putJson(adminConfigPath(NEWS) + "/footerText",
				updateJson(0, "\"by editor\""));

		assertThat(stale.statusCode()).isEqualTo(409);
		Map<String, Object> problem = jsonOf(stale);
		assertThat(problem).containsEntry("code", "CONFIG_VERSION_CONFLICT");
		assertThat(problem).containsEntry("key", "footerText");
		assertThat(((Number) problem.get("currentVersion")).longValue()).isEqualTo(1);
		assertThat(problem).containsEntry("lastModifiedBy", ADMIN_USERNAME);
		assertThat(itemOf(jsonOf(get(adminConfigPath(NEWS))), "footerText"))
				.containsEntry("value", "by admin");
	}

	@Test
	void operationalParametersAreNotPartOfSiteConfig() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		Map<String, Object> body = jsonOf(get(adminConfigPath(NEWS)));
		assertThat(itemKeysOf(body)).containsExactlyInAnyOrderElementsOf(TWELVE_KEYS);

		HttpResponse<String> unknown = putJson(adminConfigPath(NEWS) + "/mediaSizeLimit",
				updateJson(0, "10"));

		assertThat(unknown.statusCode()).isEqualTo(400);
		assertThat(jsonOf(unknown)).containsEntry("code", "UNKNOWN_CONFIG_KEY");
	}

	@Test
	void theAdminConfigEndpointsRequireALogin() throws IOException, InterruptedException {
		// 直接落库而不是走建站接口：建站要登录，登录后的会话会让下面两个断言不再是“未登录”。
		jdbc.update("insert into site (site_code, name, enabled, created_at) values (?, ?, true, now())",
				NEWS, "News Site");

		assertThat(get(adminConfigPath(NEWS)).statusCode()).isEqualTo(401);
		assertThat(putJson(adminConfigPath(NEWS) + "/siteName", updateJson(0, "\"News\""))
				.statusCode()).isEqualTo(401);
	}

	@Test
	void thePublicConfigOfADisabledSiteIsNotFound() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		loginAsSuperAdmin();
		assertThat(patchJson("/api/admin/sites/" + NEWS, "{\"enabled\":false}").statusCode())
				.isEqualTo(200);

		HttpResponse<String> publicConfig = get(publicConfigPath(NEWS));

		assertThat(publicConfig.statusCode()).isEqualTo(404);
		assertThat(jsonOf(publicConfig)).containsEntry("code", "SITE_NOT_FOUND");
	}

	@Test
	void defaultKeywordsAreACollectionAndAnEmptyListIsStillAConfiguredValue()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		assertThat(putJson(adminConfigPath(NEWS) + "/defaultKeywords",
				updateJson(0, "[\"travel\",\"tips\"]")).statusCode()).isEqualTo(200);
		assertThat(valuesOf(jsonOf(get(publicConfigPath(NEWS)))))
				.containsEntry("defaultKeywords", List.of("travel", "tips"));

		assertThat(putJson(adminConfigPath(NEWS) + "/defaultKeywords",
				updateJson(1, "[]")).statusCode()).isEqualTo(200);
		Map<String, Object> publicBody = jsonOf(get(publicConfigPath(NEWS)));
		assertThat(valuesOf(publicBody)).containsEntry("defaultKeywords", List.of());
		assertThat(configuredOf(publicBody))
				.as("空列表也是明确配置过的值，与\"从未配置\"可区分")
				.containsEntry("defaultKeywords", true);
	}

	@Test
	void aMissingExpectedVersionIsRejectedInsteadOfCrashing() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		HttpResponse<String> missing = putJson(adminConfigPath(NEWS) + "/siteName",
				"{\"value\":\"News\"}");

		assertThat(missing.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(missing)))
				.containsEntry("expectedVersion", "EXPECTED_VERSION_REQUIRED");
	}

	@Test
	void aMissingValueIsReportedAsRequiredRatherThanAsATypeMismatch()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		HttpResponse<String> missing = putJson(adminConfigPath(NEWS) + "/siteName",
				"{\"expectedVersion\":0}");
		HttpResponse<String> nullValue = putJson(adminConfigPath(NEWS) + "/siteName",
				updateJson(0, "null"));

		assertThat(missing.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(missing))).containsEntry("siteName", "VALUE_REQUIRED");
		assertThat(nullValue.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(nullValue))).containsEntry("siteName", "VALUE_REQUIRED");
	}

	@Test
	void everyKeywordMustBeAString() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		HttpResponse<String> mixed = putJson(adminConfigPath(NEWS) + "/defaultKeywords",
				updateJson(0, "[\"travel\", 1]"));

		assertThat(mixed.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(mixed)))
				.containsEntry("defaultKeywords", "VALUE_TYPE_MISMATCH");
	}

	@Test
	void aPlatformSuperAdminIsNotASiteMemberAndGetsNotFound() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");

		HttpResponse<String> read = get(adminConfigPath(NEWS));

		assertThat(read.statusCode()).isEqualTo(404);
		assertThat(jsonOf(read)).containsEntry("code", "SITE_NOT_FOUND");
	}

	@Test
	void pagingParametersAreBounded() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		HttpResponse<String> negativePage = get(changesPath(NEWS) + "?page=-1");
		HttpResponse<String> emptyPage = get(changesPath(NEWS) + "?size=0");

		assertThat(negativePage.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(negativePage))).containsEntry("page", "PAGE_OUT_OF_RANGE");
		assertThat(emptyPage.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(emptyPage))).containsEntry("size", "SIZE_OUT_OF_RANGE");
	}

	@Test
	void theChangeHistoryIsPagedNewestFirst() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);
		for (int version = 0; version < 3; version++) {
			assertThat(putJson(adminConfigPath(NEWS) + "/tagline",
					updateJson(version, "\"v" + (version + 1) + "\"")).statusCode()).isEqualTo(200);
		}

		Map<String, Object> firstPage = jsonOf(get(changesPath(NEWS) + "?page=0&size=2"));
		Map<String, Object> lastPage = jsonOf(get(changesPath(NEWS) + "?page=1&size=2"));

		assertThat(itemsOf(firstPage)).hasSize(2);
		assertThat(((Number) firstPage.get("total")).longValue()).isEqualTo(3);
		assertThat(((Number) firstPage.get("totalPages")).intValue()).isEqualTo(2);
		assertThat(itemsOf(firstPage).get(0)).containsEntry("newValue", "v3");
		assertThat(itemsOf(lastPage)).hasSize(1);
		assertThat(itemsOf(lastPage).get(0)).containsEntry("newValue", "v1");
		assertThat(get(changesPath(NEWS) + "?size=101").statusCode()).isEqualTo(400);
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
		jdbc.update("insert into site_membership (site_id, staff_account_id, role, created_at)"
				+ " values (?, ?, ?, now())", siteId, accountId, role);
	}

	private void login(String username) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(username, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private String adminConfigPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/config";
	}

	private String changesPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/config-changes";
	}

	private String publicConfigPath(String siteCode) {
		return "/api/public/sites/" + siteCode + "/config";
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> itemsOf(Map<String, Object> page) {
		return (List<Map<String, Object>>) page.get("items");
	}

	private String updateJson(long expectedVersion, String rawJsonValue) {
		return "{\"expectedVersion\":" + expectedVersion + ",\"value\":" + rawJsonValue + "}";
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> valuesOf(Map<String, Object> body) {
		return (Map<String, Object>) body.get("values");
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> configuredOf(Map<String, Object> body) {
		return (Map<String, Object>) body.get("configured");
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> fieldErrorsOf(Map<String, Object> problem) {
		return (Map<String, Object>) problem.get("errors");
	}

	private String fieldErrorOf(HttpResponse<String> response, String key) throws IOException {
		return (String) fieldErrorsOf(jsonOf(response)).get(key);
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> itemOf(Map<String, Object> body, String key) {
		return ((List<Map<String, Object>>) body.get("items")).stream()
				.filter(item -> key.equals(item.get("key")))
				.findFirst()
				.orElseThrow();
	}

	private long itemVersionOf(HttpResponse<String> response, String key) throws IOException {
		return ((Number) itemOf(jsonOf(response), key).get("version")).longValue();
	}

	@SuppressWarnings("unchecked")
	private Set<String> itemKeysOf(Map<String, Object> body) {
		return Set.copyOf(((List<Map<String, Object>>) body.get("items")).stream()
				.map(item -> (String) item.get("key"))
				.toList());
	}
}
