package cn.tripcrm.cms.server.article;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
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
 * 工单 16 的 HTTP 主接缝验收：结构化差异接口的首次发布基准、已发布文章的线上/待审对比、
 * 各审核阶段可读性、无活动 Revision 的 409、匿名与跨站点隔离，以及接口的只读性。
 * 全部通过真实 HTTP 打 /api/admin/...，断言只看状态码与响应体。
 */
class ArticleDiffApiTest extends HttpApiSeamTest {

	private static final String SITE = "diff-site";
	private static final String OTHER_SITE = "diff-other-site";
	private static final String ADMIN = "diff-admin";
	private static final String EDITOR = "diff-editor";
	private static final String AUDITOR = "diff-auditor";
	private static final String OUTSIDER = "diff-outsider";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	@Autowired
	private PasswordHasher passwordHasher;

	@Test
	void firstPublicationDiffHasNoBaselineAndTreatsEveryFieldAsAdded() throws Exception {
		long columnId = setUp();
		long articleId = createDraft(EDITOR, draft("First post", "first-post", "First summary", columnId,
				"line one\nline two", "Travel"));

		login(EDITOR);
		HttpResponse<String> response = get(diffPath(articleId));
		assertThat(response.statusCode()).isEqualTo(200);
		Map<String, Object> body = jsonOf(response);
		assertThat(body.get("baseline")).as("首次发布没有线上基准").isNull();
		assertThat(body.get("publishedVersion")).isNull();
		assertThat(body).containsEntry("publicationType", "INITIAL_PUBLICATION");
		assertThat(number(body, "revisionVersion")).isEqualTo(1);

		Map<String, Object> revision = mapOf(body, "revision");
		assertThat(revision).containsEntry("title", "First post")
				.containsEntry("bodyMarkdown", "line one\nline two")
				.containsEntry("reviewState", "DRAFT");

		List<Map<String, Object>> fields = listOf(body, "fields");
		assertThat(fields).extracting(field -> field.get("field"))
				.contains("title", "summary", "columnId", "accessPolicy", "seoTitle");
		assertThat(field(fields, "title")).containsEntry("oldValue", null)
				.containsEntry("newValue", "First post").containsEntry("changed", true);

		Map<String, Object> bodyDiff = mapOf(body, "body");
		assertThat(bodyDiff).containsEntry("baselineMarkdown", "")
				.containsEntry("revisionMarkdown", "line one\nline two");
		assertThat(listOf(bodyDiff, "lineDiffs")).isNotEmpty()
				.allSatisfy(segment -> assertThat(segment).containsEntry("kind", "ADDED"));

		Map<String, Object> tags = mapOf(body, "tags");
		assertThat(listOf(tags, "added")).extracting(tag -> tag.get("name")).contains("Travel");
		assertThat(listOf(tags, "current")).extracting(tag -> tag.get("name")).contains("Travel");
		assertThat(listOf(tags, "removed")).isEmpty();

		assertThat(get(publicArticlePath("first-post")).statusCode())
				.as("差异接口是只读，草稿仍不对前台可见").isEqualTo(404);
	}

	@Test
	void publishedArticleUpdateDiffComparesLiveAndPendingContent() throws Exception {
		long columnId = setUp();
		long articleId = createDraft(EDITOR, draft("Alpha", "alpha-post", "Alpha summary", columnId,
				"Alpha body\nsecond line", "Travel"));
		submitAndApprove(articleId);

		login(EDITOR);
		Map<String, Object> update = new LinkedHashMap<>();
		update.put("expectedVersion", 3);
		update.put("title", "Alpha revised");
		update.put("slug", "alpha-post");
		update.put("columnId", columnId);
		update.put("summary", "Alpha revised summary");
		update.put("bodyMarkdown", "Alpha body\nnew second line");
		update.put("tagNames", List.of("Travel", "Food"));
		update.put("accessPolicy", "SUBSCRIBED");
		HttpResponse<String> edited = putJson(articlePath(articleId), json(update));
		assertThat(edited.statusCode()).isEqualTo(200);
		assertThat(jsonOf(edited)).containsEntry("version", 4);

		Map<String, Object> body = jsonOf(get(diffPath(articleId)));
		assertThat(body).containsEntry("publicationType", "CONTENT_UPDATE");
		assertThat(number(body, "publishedVersion")).isEqualTo(3);
		assertThat(number(body, "revisionVersion")).isEqualTo(4);

		Map<String, Object> baseline = mapOf(body, "baseline");
		assertThat(baseline).containsEntry("title", "Alpha")
				.containsEntry("bodyMarkdown", "Alpha body\nsecond line")
				.containsEntry("columnName", "News");
		assertThat(listOf(baseline, "tags")).extracting(tag -> tag.get("name"))
				.containsExactly("Travel");
		Map<String, Object> revision = mapOf(body, "revision");
		assertThat(revision).containsEntry("title", "Alpha revised")
				.containsEntry("accessPolicy", "SUBSCRIBED")
				.containsEntry("reviewState", "DRAFT");

		List<Map<String, Object>> fields = listOf(body, "fields");
		assertThat(field(fields, "title")).containsEntry("oldValue", "Alpha")
				.containsEntry("newValue", "Alpha revised").containsEntry("changed", true);
		assertThat(field(fields, "accessPolicy")).containsEntry("oldValue", "FREE")
				.containsEntry("newValue", "SUBSCRIBED");

		Map<String, Object> bodyDiff = mapOf(body, "body");
		List<Map<String, Object>> lineDiffs = listOf(bodyDiff, "lineDiffs");
		assertThat(lineDiffs).extracting(segment -> segment.get("kind"))
				.contains("UNCHANGED", "ADDED", "REMOVED");
		assertThat(lineDiffs).anySatisfy(segment ->
				assertThat(stringsOf(segment, "lines")).contains("Alpha body"));
		assertThat(bodyDiff).containsEntry("baselineMarkdown", "Alpha body\nsecond line")
				.containsEntry("revisionMarkdown", "Alpha body\nnew second line");

		Map<String, Object> tags = mapOf(body, "tags");
		assertThat(listOf(tags, "added")).extracting(tag -> tag.get("name")).contains("Food");
		assertThat(listOf(tags, "removed")).isEmpty();
		assertThat(listOf(tags, "current")).extracting(tag -> tag.get("name"))
				.contains("Travel", "Food");

		Map<String, Object> live = jsonOf(get(publicArticlePath("alpha-post")));
		assertThat((String) live.get("bodyHtml")).as("审核前前台仍只读到旧线上版本")
				.contains("Alpha body").doesNotContain("Alpha revised");
	}

	@Test
	void diffComparesPublishedTagSnapshotWithDraftTags() throws Exception {
		long columnId = setUp();
		long articleId = createDraft(EDITOR, draft("Tagged", "tagged-post", "Tagged summary", columnId,
				"Tagged body", "Travel"));
		submitAndApprove(articleId);

		login(EDITOR);
		Map<String, Object> update = new LinkedHashMap<>();
		update.put("expectedVersion", 3);
		update.put("title", "Tagged");
		update.put("slug", "tagged-post");
		update.put("columnId", columnId);
		update.put("summary", "Tagged summary");
		update.put("bodyMarkdown", "Tagged body");
		update.put("tagNames", List.of("Travel", "Food"));
		update.put("accessPolicy", "FREE");
		assertThat(putJson(articlePath(articleId), json(update)).statusCode()).isEqualTo(200);

		Map<String, Object> body = jsonOf(get(diffPath(articleId)));
		assertThat(listOf(mapOf(body, "baseline"), "tags")).extracting(tag -> tag.get("name"))
				.as("线上基准必须是发布时冻结的标签，而不是草稿当前的标签关联")
				.containsExactly("Travel");
		assertThat(listOf(mapOf(body, "revision"), "tags")).extracting(tag -> tag.get("name"))
				.contains("Travel", "Food");
		Map<String, Object> tags = mapOf(body, "tags");
		assertThat(listOf(tags, "added")).extracting(tag -> tag.get("name")).containsExactly("Food");
		assertThat(listOf(tags, "removed")).isEmpty();
		assertThat(listOf(tags, "current")).extracting(tag -> tag.get("name"))
				.contains("Travel", "Food");
	}

	@Test
	void diffFallsBackToArticleTagsWhenPublishedSnapshotIsMissing() throws Exception {
		long columnId = setUp();
		long articleId = createDraft(EDITOR, draft("Legacy", "legacy-post", "Legacy summary", columnId,
				"Legacy body", "Travel"));
		submitAndApprove(articleId);

		login(EDITOR);
		Map<String, Object> update = new LinkedHashMap<>();
		update.put("expectedVersion", 3);
		update.put("title", "Legacy");
		update.put("slug", "legacy-post");
		update.put("columnId", columnId);
		update.put("summary", "Legacy summary");
		update.put("bodyMarkdown", "Legacy body");
		update.put("tagNames", List.of("Travel"));
		update.put("accessPolicy", "FREE");
		assertThat(putJson(articlePath(articleId), json(update)).statusCode()).isEqualTo(200);

		// 模拟 V15 之后、发布冻结逻辑之前上线的旧数据：没有冻结标签，也没有冻结栏目。
		jdbc.update("delete from published_version_tag where published_version_id = "
				+ "(select id from published_version where article_id = ? and superseded_at is null)",
				articleId);
		jdbc.update("update published_version set column_id = null "
				+ "where article_id = ? and superseded_at is null", articleId);

		Map<String, Object> body = jsonOf(get(diffPath(articleId)));
		assertThat(listOf(mapOf(body, "baseline"), "tags")).extracting(tag -> tag.get("name"))
				.as("缺快照的旧线上版本不能把基准算成空集")
				.containsExactly("Travel");
		Map<String, Object> tags = mapOf(body, "tags");
		assertThat(listOf(tags, "added")).isEmpty();
		assertThat(listOf(tags, "removed")).isEmpty();
		assertThat(listOf(tags, "current")).extracting(tag -> tag.get("name")).contains("Travel");
	}

	@Test
	void diffIsUnavailableOnceTheApprovedRevisionHasTakenEffect() throws Exception {
		long columnId = setUp();
		long articleId = createDraft(EDITOR, draft("Live", "live-post", "Live summary", columnId,
				"Live body"));
		submitAndApprove(articleId);

		HttpResponse<String> response = get(diffPath(articleId));
		assertThat(response.statusCode()).as("已生效的 APPROVED 不是活动编辑版本").isEqualTo(409);
		assertThat(jsonOf(response)).containsEntry("code", "ARTICLE_DIFF_NOT_AVAILABLE");
	}

	@Test
	void diffIsReadableAcrossDraftInReviewAndRejectedRevisions() throws Exception {
		long columnId = setUp();
		long articleId = createDraft(EDITOR, draft("Cycle", "cycle-post", "Cycle summary", columnId,
				"Cycle body"));

		login(EDITOR);
		assertThat(mapOf(jsonOf(get(diffPath(articleId))), "revision"))
				.containsEntry("reviewState", "DRAFT");

		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", 1, "note", "Ready"))).statusCode()).isEqualTo(200);
		login(AUDITOR);
		Map<String, Object> inReview = jsonOf(get(diffPath(articleId)));
		assertThat(inReview).containsEntry("publicationType", "INITIAL_PUBLICATION");
		assertThat(mapOf(inReview, "revision")).containsEntry("reviewState", "IN_REVIEW");

		assertThat(postJson(reviewPath(articleId), json(Map.of("expectedVersion", 2,
				"decision", "REJECT", "reason", "Rewrite the lead"))).statusCode()).isEqualTo(200);
		login(EDITOR);
		assertThat(mapOf(jsonOf(get(diffPath(articleId))), "revision"))
				.containsEntry("reviewState", "REJECTED");
	}

	@Test
	void diffRequiresAuthenticationAndIsSiteIsolated() throws Exception {
		assertThat(get(diffPath(999L)).statusCode()).as("匿名访问后台接口 401").isEqualTo(401);

		long columnId = setUp();
		long articleId = createDraft(EDITOR, draft("Private", "private-post", "Private summary",
				columnId, "Private body"));

		createSite(OTHER_SITE, "Other Site");
		addMember(OTHER_SITE, OUTSIDER, "EDITOR");
		login(OUTSIDER);
		HttpResponse<String> crossSite = get(diffPath(articleId));
		assertThat(crossSite.statusCode()).as("非本站成员统一 404，不泄露文章存在").isEqualTo(404);
		assertThat(jsonOf(crossSite)).containsEntry("code", "SITE_NOT_FOUND");
	}

	// ---- helpers ----

	private long setUp() throws Exception {
		createSite(SITE, "Diff Site");
		addMember(SITE, ADMIN, "ADMIN");
		addMember(SITE, EDITOR, "EDITOR");
		addMember(SITE, AUDITOR, "AUDITOR");
		return createColumn(SITE, "news", "News");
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
				+ " values (?, ?, true, now())", username, passwordHasher.hash(MEMBER_PASSWORD));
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

	private long createColumn(String siteCode, String code, String name)
			throws IOException, InterruptedException {
		login(ADMIN);
		HttpResponse<String> created = postJson("/api/admin/sites/" + siteCode + "/columns",
				json(Map.of("code", code, "name", name, "sortOrder", 10)));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private Map<String, Object> draft(String title, String slug, String summary, long columnId,
			String body, String... tagNames) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("title", title);
		payload.put("slug", slug);
		payload.put("summary", summary);
		payload.put("columnId", columnId);
		payload.put("bodyMarkdown", body);
		payload.put("accessPolicy", "FREE");
		if (tagNames.length > 0) {
			payload.put("tagNames", List.of(tagNames));
		}
		return payload;
	}

	private long createDraft(String username, Map<String, Object> payload)
			throws IOException, InterruptedException {
		login(username);
		HttpResponse<String> created = postJson("/api/admin/sites/" + SITE + "/articles", json(payload));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	/** 版本 1 的草稿：提审到版本 2，认可即上线到版本 3。 */
	private void submitAndApprove(long articleId) throws IOException, InterruptedException {
		login(EDITOR);
		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", 1))).statusCode()).isEqualTo(200);
		login(AUDITOR);
		assertThat(postJson(reviewPath(articleId),
				json(Map.of("expectedVersion", 2, "decision", "APPROVE"))).statusCode()).isEqualTo(200);
	}

	private String publicArticlePath(String slug) {
		return "/api/public/sites/" + SITE + "/articles/" + slug;
	}

	private String articlePath(long articleId) {
		return "/api/admin/sites/" + SITE + "/articles/" + articleId;
	}

	private String reviewPath(long articleId) {
		return articlePath(articleId) + "/reviews";
	}

	private String diffPath(long articleId) {
		return articlePath(articleId) + "/diff";
	}

	private long number(Map<String, Object> json, String field) {
		return ((Number) json.get(field)).longValue();
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> mapOf(Map<String, Object> json, String field) {
		return (Map<String, Object>) json.get(field);
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> listOf(Map<String, Object> json, String field) {
		return (List<Map<String, Object>>) json.get(field);
	}

	@SuppressWarnings("unchecked")
	private List<String> stringsOf(Map<String, Object> json, String field) {
		return (List<String>) json.get(field);
	}

	private Map<String, Object> field(List<Map<String, Object>> fields, String name) {
		return fields.stream().filter(item -> name.equals(item.get("field")))
				.findFirst().orElseThrow(() -> new AssertionError("missing diff field " + name));
	}

	private String json(Map<String, Object> payload) {
		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		}
	}
}
