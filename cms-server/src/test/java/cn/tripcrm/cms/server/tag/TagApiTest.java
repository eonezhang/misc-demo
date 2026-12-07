package cn.tripcrm.cms.server.tag;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 06 验收项（HTTP 主接缝）：归一化复用、繁简不合并、改名即时可见、合并转移引用并停用源、
 * 停用标签不可被新引用选中、有引用禁止物理删除、改名/合并/停用/删除的权限矩阵与 404、
 * expectedVersion 409、每篇标签上限读自站点配置（默认 10，5–10，越界被拒）。
 */
class TagApiTest extends HttpApiSeamTest {

	private static final String NEWS = "news";
	private static final String TRAVEL = "travel";
	private static final String ADMIN_USERNAME = "tag-admin";
	private static final String SECOND_ADMIN_USERNAME = "tag-admin-two";
	private static final String EDITOR_USERNAME = "tag-editor";
	private static final String SECOND_EDITOR_USERNAME = "tag-editor-two";
	private static final String AUDITOR_USERNAME = "tag-auditor";
	private static final String OUTSIDER_USERNAME = "tag-outsider";
	private static final String OTHER_SITE_ADMIN_USERNAME = "tag-travel-admin";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	@Autowired
	private PasswordHasher passwordHasher;

	/** 工单 08 给 article_tag 补了文章外键，标签测试也要先落真实文章，token → id 在每个用例内稳定。 */
	private final Map<Long, Long> articleIds = new java.util.HashMap<>();

	@Test
	void namesThatDifferOnlyByCaseOrSurroundingWhitespaceReuseTheExistingTag()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		login(EDITOR_USERNAME);

		HttpResponse<String> first = postJson(adminTagsPath(NEWS), createJson("Travel"));
		assertThat(first.statusCode()).isEqualTo(201);
		long id = idOf(jsonOf(first));
		assertThat(jsonOf(first))
				.containsEntry("name", "Travel")
				.containsEntry("version", 1)
				.containsEntry("referenceCount", 0);

		HttpResponse<String> lower = postJson(adminTagsPath(NEWS), createJson("travel"));
		assertThat(lower.statusCode()).as("忽略大小写差异时复用既有标签").isEqualTo(200);
		assertThat(idOf(jsonOf(lower))).isEqualTo(id);
		assertThat(jsonOf(lower)).containsEntry("name", "Travel");

		HttpResponse<String> padded = postJson(adminTagsPath(NEWS), createJson("  TRAVEL  "));
		assertThat(padded.statusCode()).as("去首尾空白后复用既有标签").isEqualTo(200);
		assertThat(idOf(jsonOf(padded))).isEqualTo(id);

		assertThat(itemsOf(get(adminTagsPath(NEWS)))).as("词表里只有一个 Travel")
				.hasSize(1);
	}

	@Test
	void simplifiedAndTraditionalChineseStayTwoDistinctTags() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		login(EDITOR_USERNAME);

		long simplified = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("旅游"))));
		long traditional = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("旅遊"))));

		assertThat(simplified).as("繁体与简体不做归一，各自成词").isNotEqualTo(traditional);
		assertThat(itemsOf(get(adminTagsPath(NEWS)))).hasSize(2);
	}

	@Test
	void normalizedNamesAreUniqueWithinASiteButRepeatableAcrossSites()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		createSite(TRAVEL, "Travel Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(TRAVEL, SECOND_EDITOR_USERNAME, "EDITOR");

		login(EDITOR_USERNAME);
		assertThat(postJson(adminTagsPath(NEWS), createJson("Travel")).statusCode()).isEqualTo(201);
		login(SECOND_EDITOR_USERNAME);
		assertThat(postJson(adminTagsPath(TRAVEL), createJson("travel")).statusCode())
				.as("同名归一化结果可在另一个站点重新出现").isEqualTo(201);
	}

	@Test
	void invalidTagNamesAreRejected() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		login(EDITOR_USERNAME);

		HttpResponse<String> blank = postJson(adminTagsPath(NEWS), createJson("   "));
		assertThat(blank.statusCode()).isEqualTo(400);
		Map<String, Object> blankBody = jsonOf(blank);
		assertThat(blankBody).containsEntry("code", "INVALID_TAG_REQUEST");
		assertThat(blankBody.get("errors")).isEqualTo(Map.of("name", "NAME_REQUIRED"));
		assertThat(blankBody.get("errorMessages")).isEqualTo(Map.of("name", "名称不能为空"));

		HttpResponse<String> enTooLong = postJsonWithAcceptLanguage(adminTagsPath(NEWS),
				createJson("x".repeat(31)), "en");
		assertThat(enTooLong.statusCode())
				.as("标签名 1–30 字符").isEqualTo(400);
		Map<String, Object> tooLongBody = jsonOf(enTooLong);
		assertThat(tooLongBody).containsEntry("code", "INVALID_TAG_REQUEST");
		assertThat(tooLongBody.get("errors")).isEqualTo(Map.of("name", "NAME_TOO_LONG"));
		assertThat(tooLongBody.get("errorMessages")).isEqualTo(Map.of("name", "Name exceeds the maximum allowed length"));

		assertThat(postJson(adminTagsPath(NEWS), createJson("  " + "x".repeat(30) + "  ")).statusCode())
				.as("首尾空白在计数前裁剪，恰好 30 字符合法").isEqualTo(201);
	}

	@Test
	void renameIsImmediatelyVisibleThroughReferencesThatPointAtTheTagId()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(EDITOR_USERNAME);
		long id = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Travel"))));
		insertReference(NEWS, 100L, id);

		login(ADMIN_USERNAME);
		HttpResponse<String> renamed = putJson(adminTagPath(NEWS, id), renameJson(1, "Journey"));
		assertThat(renamed.statusCode()).isEqualTo(200);
		assertThat(jsonOf(renamed)).containsEntry("name", "Journey").containsEntry("version", 2);

		Map<String, Object> after = tagById(itemsOf(get(adminTagsPath(NEWS))), id);
		assertThat(after).containsEntry("name", "Journey");
		assertThat(refCountOf(after)).as("引用仍按 id 指向同一标签，下一次读取即见新名字").isEqualTo(1);
	}

	@Test
	void renameToAnExistingNormalizedNameIsRejected() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(EDITOR_USERNAME);
		long travelId = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Travel"))));
		postJson(adminTagsPath(NEWS), createJson("Trip"));

		login(ADMIN_USERNAME);
		HttpResponse<String> conflict = putJson(adminTagPath(NEWS, travelId), renameJson(1, "trip"));
		assertThat(conflict.statusCode()).isEqualTo(409);
		assertThat(jsonOf(conflict)).containsEntry("code", "TAG_NAME_CONFLICT");
	}

	@Test
	void mergeTransfersEveryReferenceToTheTargetDeduplicatesAndDeactivatesTheSource()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(EDITOR_USERNAME);
		long sourceId = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Travel"))));
		long targetId = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Trip"))));
		insertReference(NEWS, 100L, sourceId);
		insertReference(NEWS, 101L, sourceId);
		insertReference(NEWS, 100L, targetId);
		insertReference(NEWS, 102L, targetId);

		login(ADMIN_USERNAME);
		HttpResponse<String> merged = postJson(mergePath(NEWS, sourceId), mergeJson(1, targetId));
		assertThat(merged.statusCode()).isEqualTo(200);
		assertThat(jsonOf(merged)).containsEntry("enabled", false).containsEntry("version", 2);

		List<Map<String, Object>> items = itemsOf(get(adminTagsPath(NEWS)));
		assertThat(refCountOf(tagById(items, sourceId))).as("源的引用全部转走").isZero();
		assertThat(refCountOf(tagById(items, targetId)))
				.as("100 同时引用二者，合并后不重复计算，目标得到 100/101/102 三条").isEqualTo(3);
		assertThat(tagById(items, sourceId)).containsEntry("enabled", false);
	}

	@Test
	void aDeactivatedTagCannotBeSelectedForNewReferences() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(EDITOR_USERNAME);
		long id = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Travel"))));
		insertReference(NEWS, 100L, id);

		login(ADMIN_USERNAME);
		assertThat(postJson(deactivatePath(NEWS, id), deactivateJson(1)).statusCode()).isEqualTo(200);
		assertThat(refCountOf(tagById(itemsOf(get(adminTagsPath(NEWS))), id)))
				.as("停用不清空已有引用，历史文章保留").isEqualTo(1);

		login(EDITOR_USERNAME);
		HttpResponse<String> reuse = postJson(adminTagsPath(NEWS), createJson("travel"));
		assertThat(reuse.statusCode()).isEqualTo(409);
		assertThat(jsonOf(reuse)).containsEntry("code", "TAG_DEACTIVATED");
		assertThat(postJson(adminTagsPath(NEWS), createJson("Fresh")).statusCode())
				.as("停用只锁住那个名字，新名字照常可建").isEqualTo(201);
	}

	@Test
	void tagsWithReferencesCannotBePhysicallyDeletedButUnusedOnesCan()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(EDITOR_USERNAME);
		long usedId = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Used"))));
		long unusedId = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Unused"))));
		insertReference(NEWS, 100L, usedId);

		login(ADMIN_USERNAME);
		HttpResponse<String> blocked = delete(adminTagPath(NEWS, usedId));
		assertThat(blocked.statusCode()).isEqualTo(409);
		assertThat(jsonOf(blocked)).containsEntry("code", "TAG_HAS_REFERENCES");
		assertThat(delete(adminTagPath(NEWS, unusedId)).statusCode())
				.as("无引用允许物理删除").isEqualTo(204);
		assertThat(itemsOf(get(adminTagsPath(NEWS)))).hasSize(1);
	}

	@Test
	void editorIsForbiddenFromAllFourGovernanceActionsButAdminIsAllowed()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(NEWS, AUDITOR_USERNAME, "AUDITOR");
		login(EDITOR_USERNAME);
		long id = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Travel"))));
		long target = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Trip"))));

		assertThat(putJson(adminTagPath(NEWS, id), renameJson(1, "Journey")).statusCode())
				.as("改名需 tag:rename").isEqualTo(403);
		assertThat(postJson(mergePath(NEWS, id), mergeJson(1, target)).statusCode())
				.as("合并需 tag:merge").isEqualTo(403);
		assertThat(postJson(deactivatePath(NEWS, id), deactivateJson(1)).statusCode())
				.as("停用需 tag:deactivate").isEqualTo(403);
		assertThat(delete(adminTagPath(NEWS, id)).statusCode())
				.as("删除需 tag:delete").isEqualTo(403);
		assertThat(jsonOf(putJson(adminTagPath(NEWS, id), renameJson(1, "Journey"))))
				.containsEntry("code", "FORBIDDEN");

		login(AUDITOR_USERNAME);
		assertThat(putJson(adminTagPath(NEWS, id), renameJson(1, "Journey")).statusCode())
				.as("审核者同样不持词表治理权限").isEqualTo(403);

		login(ADMIN_USERNAME);
		assertThat(putJson(adminTagPath(NEWS, id), renameJson(1, "Journey")).statusCode())
				.as("站点 ADMIN 持有全部治理权限").isEqualTo(200);
	}

	@Test
	void membersOfAnotherSiteNonMembersAndUnknownTagsGetNotFound()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		createSite(TRAVEL, "Travel Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(TRAVEL, OTHER_SITE_ADMIN_USERNAME, "ADMIN");
		insertStaffAccount(OUTSIDER_USERNAME);
		login(EDITOR_USERNAME);
		long id = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Travel"))));

		login(OTHER_SITE_ADMIN_USERNAME);
		assertThat(get(adminTagsPath(NEWS)).statusCode()).isEqualTo(404);
		assertThat(putJson(adminTagPath(NEWS, id), renameJson(1, "Hacked")).statusCode()).isEqualTo(404);
		assertThat(jsonOf(get(adminTagsPath(NEWS)))).containsEntry("code", "SITE_NOT_FOUND");

		login(ADMIN_USERNAME);
		assertThat(putJson(adminTagPath(NEWS, 999999L), renameJson(1, "Ghost")).statusCode())
				.as("本站不存在的标签也是 404").isEqualTo(404);
		assertThat(jsonOf(putJson(adminTagPath(NEWS, 999999L), renameJson(1, "Ghost"))))
				.containsEntry("code", "TAG_NOT_FOUND");

		login(OUTSIDER_USERNAME);
		assertThat(get(adminTagsPath(NEWS)).statusCode()).as("无成员关系一律 404").isEqualTo(404);
	}

	@Test
	void aStaleExpectedVersionReturnsConflictWithTheOtherWritersVersionAndName()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, SECOND_ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		login(EDITOR_USERNAME);
		long id = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Travel"))));

		login(ADMIN_USERNAME);
		assertThat(putJson(adminTagPath(NEWS, id), renameJson(1, "Journey")).statusCode()).isEqualTo(200);

		login(SECOND_ADMIN_USERNAME);
		HttpResponse<String> stale = putJson(adminTagPath(NEWS, id), renameJson(1, "Voyage"));
		assertThat(stale.statusCode()).isEqualTo(409);
		Map<String, Object> problem = jsonOf(stale);
		assertThat(problem).containsEntry("code", "TAG_VERSION_CONFLICT");
		assertThat(((Number) problem.get("currentVersion")).longValue()).isEqualTo(2);
		assertThat(problem).containsEntry("lastModifiedBy", ADMIN_USERNAME);

		HttpResponse<String> staleDeactivate = postJson(deactivatePath(NEWS, id), deactivateJson(1));
		assertThat(staleDeactivate.statusCode()).as("停用同样受 expectedVersion 保护").isEqualTo(409);
		assertThat(jsonOf(staleDeactivate)).containsEntry("code", "TAG_VERSION_CONFLICT");
	}

	@Test
	void maxTagsPerArticleComesFromSiteConfigDefaultsToTenAndRejectsOutOfRange()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(ADMIN_USERNAME);

		assertThat(jsonOf(get(adminTagsPath(NEWS))).get("maxTagsPerArticle"))
				.as("未配置时有效值回落为 10").isEqualTo(10);
		assertThat(putJson(configPath(NEWS) + "/maxTagsPerArticle", configValueJson(0, 4)).statusCode())
				.as("越下界被拒").isEqualTo(400);
		assertThat(putJson(configPath(NEWS) + "/maxTagsPerArticle", configValueJson(0, 11)).statusCode())
				.as("越上界被拒").isEqualTo(400);
		assertThat(putJson(configPath(NEWS) + "/maxTagsPerArticle", configValueJson(0, 7)).statusCode())
				.as("5–10 内可配置").isEqualTo(200);
		assertThat(jsonOf(get(adminTagsPath(NEWS))).get("maxTagsPerArticle"))
				.as("词表读的是站点配置里的当前值").isEqualTo(7);
	}

	@Test
	void tagEndpointsRequireALoginAndAnEmptySiteHasAnEmptyVocabulary()
			throws IOException, InterruptedException {
		jdbc.update("insert into site (site_code, name, enabled, created_at) values (?, ?, true, now())",
				NEWS, "News Site");

		assertThat(get(adminTagsPath(NEWS)).statusCode()).isEqualTo(401);
		assertThat(postJson(adminTagsPath(NEWS), createJson("Travel")).statusCode()).isEqualTo(401);

		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		login(EDITOR_USERNAME);
		HttpResponse<String> vocabulary = get(adminTagsPath(NEWS));
		assertThat(vocabulary.statusCode()).isEqualTo(200);
		assertThat(itemsOf(vocabulary)).isEmpty();
		assertThat(jsonOf(vocabulary)).containsEntry("maxTagsPerArticle", 10);
	}

	@Test
	void aMissingExpectedVersionIsRejected() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(EDITOR_USERNAME);
		long id = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Travel"))));

		login(ADMIN_USERNAME);
		HttpResponse<String> missing = putJson(adminTagPath(NEWS, id), "{\"name\":\"Journey\"}");
		assertThat(missing.statusCode()).isEqualTo(400);
		Map<String, Object> missingBody = jsonOf(missing);
		assertThat(missingBody).containsEntry("code", "INVALID_TAG_REQUEST");
		assertThat(missingBody.get("errors")).isEqualTo(Map.of("expectedVersion", "EXPECTED_VERSION_REQUIRED"));
		assertThat(missingBody.get("errorMessages")).isEqualTo(Map.of("expectedVersion", "请提供期望版本号 expectedVersion"));

		HttpResponse<String> missingTarget = postJson(mergePath(NEWS, id), "{\"expectedVersion\":1}");
		assertThat(missingTarget.statusCode()).isEqualTo(400);
		assertThat(jsonOf(missingTarget).get("errors")).isEqualTo(Map.of("targetTagId", "TARGET_TAG_ID_REQUIRED"));
	}

	@Test
	void mergingIntoItselfOrADeactivatedTargetIsRejected() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		login(EDITOR_USERNAME);
		long sourceId = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Travel"))));
		long targetId = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Trip"))));

		login(ADMIN_USERNAME);
		HttpResponse<String> self = postJson(mergePath(NEWS, sourceId), mergeJson(1, sourceId));
		assertThat(self.statusCode()).as("合并进自己会把引用删空，必须拒绝").isEqualTo(400);
		assertThat(jsonOf(self)).containsEntry("code", "INVALID_TAG_REQUEST");

		assertThat(postJson(deactivatePath(NEWS, targetId), deactivateJson(1)).statusCode()).isEqualTo(200);
		HttpResponse<String> intoDeactivated = postJson(mergePath(NEWS, sourceId), mergeJson(1, targetId));
		assertThat(intoDeactivated.statusCode()).as("不能把引用转进停用标签").isEqualTo(409);
		assertThat(jsonOf(intoDeactivated)).containsEntry("code", "TAG_DEACTIVATED");
	}

	@Test
	void aStaleExpectedVersionOnMergeAlsoReturnsConflict() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, SECOND_ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		login(EDITOR_USERNAME);
		long sourceId = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Travel"))));
		long targetId = idOf(jsonOf(postJson(adminTagsPath(NEWS), createJson("Trip"))));

		login(ADMIN_USERNAME);
		assertThat(postJson(mergePath(NEWS, sourceId), mergeJson(1, targetId)).statusCode()).isEqualTo(200);

		login(SECOND_ADMIN_USERNAME);
		HttpResponse<String> stale = postJson(mergePath(NEWS, sourceId), mergeJson(1, targetId));
		assertThat(stale.statusCode()).as("合并同样受 expectedVersion 保护").isEqualTo(409);
		assertThat(jsonOf(stale)).containsEntry("code", "TAG_VERSION_CONFLICT");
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

	private void insertReference(String siteCode, long articleToken, long tagId) {
		long articleId = articleIds.computeIfAbsent(articleToken, token -> insertArticle(siteCode));
		jdbc.update("insert into article_tag (site_id, article_id, tag_id)"
				+ " select id, ?, ? from site where site_code = ?", articleId, tagId, siteCode);
	}

	private long insertArticle(String siteCode) {
		return jdbc.queryForObject("insert into article (site_id, publication_state, author_id, version,"
				+ " created_by, updated_by, created_at, updated_at)"
				+ " select id, 'NOT_PUBLISHED', (select min(id) from staff_account), 1,"
				+ " (select min(id) from staff_account), (select min(id) from staff_account), now(), now()"
				+ " from site where site_code = ? returning id", Long.class, siteCode);
	}

	private void login(String username) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(username, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private String adminTagsPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/tags";
	}

	private String adminTagPath(String siteCode, long tagId) {
		return adminTagsPath(siteCode) + "/" + tagId;
	}

	private String mergePath(String siteCode, long tagId) {
		return adminTagPath(siteCode, tagId) + "/merge";
	}

	private String deactivatePath(String siteCode, long tagId) {
		return adminTagPath(siteCode, tagId) + "/deactivate";
	}

	private String configPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/config";
	}

	private String createJson(String name) {
		return "{\"name\":\"" + name + "\"}";
	}

	private String renameJson(long expectedVersion, String name) {
		return "{\"expectedVersion\":" + expectedVersion + ",\"name\":\"" + name + "\"}";
	}

	private String mergeJson(long expectedVersion, long targetTagId) {
		return "{\"expectedVersion\":" + expectedVersion + ",\"targetTagId\":" + targetTagId + "}";
	}

	private String deactivateJson(long expectedVersion) {
		return "{\"expectedVersion\":" + expectedVersion + "}";
	}

	private String configValueJson(long expectedVersion, int value) {
		return "{\"expectedVersion\":" + expectedVersion + ",\"value\":" + value + "}";
	}

	private long idOf(Map<String, Object> tag) {
		return ((Number) tag.get("id")).longValue();
	}

	private int refCountOf(Map<String, Object> tag) {
		return ((Number) tag.get("referenceCount")).intValue();
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> itemsOf(HttpResponse<String> response) throws IOException {
		return (List<Map<String, Object>>) jsonOf(response).get("items");
	}

	private Map<String, Object> tagById(List<Map<String, Object>> items, long id) {
		return items.stream().filter(item -> idOf(item) == id).findFirst().orElseThrow();
	}
}
