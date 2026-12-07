package cn.tripcrm.cms.server.article;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 09 验收项（HTTP 主接缝）：提审锁定与撤回、提审前的硬校验、审核队列（默认待审、
 * 提交时间倒序、白名单排序）、认可与打回（权限、理由必填、自审自批禁令）、
 * 只增不改的审核留痕、并发审核的 409，以及 ADMIN 不持审核权限与跨站点 404。
 */
@TestPropertySource(properties = {
		"cms.search-submission.engines.indexnow.enabled=true",
		"cms.search-submission.engines.indexnow.sites.review-news.enabled=true",
		"cms.search-submission.engines.indexnow.sites.review-news.settings.key=test-indexnow-key"
})
class ArticleReviewApiTest extends HttpApiSeamTest {

	private static final String NEWS = "review-news";
	private static final String TRAVEL = "review-travel";
	private static final String EDITOR = "review-editor";
	private static final String SECOND_EDITOR = "review-editor-two";
	private static final String AUDITOR = "review-auditor";
	private static final String SECOND_AUDITOR = "review-auditor-two";
	private static final String ADMIN = "review-admin";
	private static final String OTHER_SITE_EDITOR = "review-travel-editor";
	private static final String OUTSIDER = "review-outsider";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	@Autowired
	private PasswordHasher passwordHasher;

	@Test
	void submittingLocksTheRevisionAndWithdrawingRestoresTheDraft() throws Exception {
		createSite(NEWS, "Review Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, SECOND_EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");

		long columnId = createColumn(NEWS);
		long articleId = draftWithColumn(EDITOR, columnId);
		login(EDITOR);

		HttpResponse<String> submitted = postJson(submissionPath(articleId),
				json(Map.of("expectedVersion", 1, "note", "Please review the opening paragraph")));
		assertThat(submitted.statusCode()).isEqualTo(200);
		Map<String, Object> submittedBody = jsonOf(submitted);
		assertThat(submittedBody).containsEntry("reviewState", "IN_REVIEW")
				.containsEntry("version", 2);
		Map<String, Object> submission = submissionOf(submittedBody);
		assertThat(submission).containsEntry("note", "Please review the opening paragraph")
				.containsEntry("submittedByUsername", EDITOR);
		assertThat(submission.get("submittedAt")).isNotNull();

		HttpResponse<String> lockedEdit = putJson(articlePath(articleId),
				updateJson(2, "Locked", "locked-edit", columnId, "edited while in review"));
		assertThat(lockedEdit.statusCode()).as("待审内容锁定不可编辑").isEqualTo(409);
		assertThat(jsonOf(lockedEdit)).containsEntry("code", "ARTICLE_NOT_EDITABLE")
				.containsEntry("reviewState", "IN_REVIEW");

		assertThat(postJson(submissionPath(articleId), json(Map.of("expectedVersion", 2))).statusCode())
				.as("同一份内容不能重复提审").isEqualTo(409);

		HttpResponse<String> withdrawn = postJson(withdrawalPath(articleId),
				json(Map.of("expectedVersion", 2)));
		assertThat(withdrawn.statusCode()).isEqualTo(200);
		assertThat(jsonOf(withdrawn)).containsEntry("reviewState", "DRAFT")
				.containsEntry("version", 3);
		assertThat(submissionOf(jsonOf(withdrawn))).as("撤回后不再有待审提交").isNull();

		HttpResponse<String> editableAgain = putJson(articlePath(articleId),
				updateJson(3, "Editable", "editable-again", columnId, "fixed a typo"));
		assertThat(editableAgain.statusCode()).isEqualTo(200);
		assertThat(jsonOf(editableAgain)).containsEntry("reviewState", "DRAFT");

		HttpResponse<String> resubmitted = postJson(submissionPath(articleId),
				json(Map.of("expectedVersion", 4, "note", "Ready now")));
		assertThat(resubmitted.statusCode()).isEqualTo(200);
		assertThat(jsonOf(resubmitted)).containsEntry("reviewState", "IN_REVIEW");

		login(AUDITOR);
		assertThat(postJson(submissionPath(articleId), json(Map.of("expectedVersion", 5))).statusCode())
				.as("AUDITOR 不持 article:submit").isEqualTo(403);
		login(SECOND_EDITOR);
		assertThat(postJson(withdrawalPath(articleId), json(Map.of("expectedVersion", 5))).statusCode())
				.as("只有作者能撤回自己的提交").isEqualTo(403);
	}


	@Test
	void submissionIsRejectedWithAnItemisedListUntilEveryPrerequisiteHolds() throws Exception {
		createSite(NEWS, "Review Site");
		createSite(TRAVEL, "Travel Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		long columnId = createColumn(NEWS);
		long foreignMediaId = insertMedia(TRAVEL, "png");

		login(EDITOR);
		Map<String, Object> draft = new LinkedHashMap<>();
		draft.put("title", "Not ready");
		draft.put("slug", "not-ready");
		draft.put("bodyMarkdown", "![missing](media://999999) ![foreign](media://" + foreignMediaId + ")");
		draft.put("tagNames", List.of("One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight",
				"Nine", "Ten"));
		HttpResponse<String> created = postJson(articlesPath(), json(draft));
		assertThat(created.statusCode()).isEqualTo(201);
		long articleId = ((Number) jsonOf(created).get("id")).longValue();

		login(ADMIN);
		assertThat(putJson("/api/admin/sites/" + NEWS + "/config/maxTagsPerArticle",
				json(Map.of("expectedVersion", 0, "value", 5))).statusCode()).isEqualTo(200);

		login(EDITOR);
		HttpResponse<String> rejected = postJson(submissionPath(articleId),
				json(Map.of("expectedVersion", 1, "note", "Please review")));
		assertThat(rejected.statusCode()).as("提审前硬校验失败").isEqualTo(400);
		assertThat(jsonOf(rejected)).containsEntry("code", "ARTICLE_SUBMISSION_REJECTED");
		List<Map<String, Object>> problems = problemsOf(jsonOf(rejected));
		assertThat(problems).anySatisfy(problem -> assertThat(problem)
				.containsEntry("field", "columnId").containsEntry("code", "COLUMN_REQUIRED"));
		assertThat(problems).anySatisfy(problem -> assertThat(problem)
				.containsEntry("field", "tags").containsEntry("code", "TAG_LIMIT_EXCEEDED")
				.containsEntry("limit", 5));
		assertThat(problems).filteredOn(problem -> "bodyMedia".equals(problem.get("field")))
				.extracting(problem -> ((Number) problem.get("mediaId")).longValue())
				.containsExactlyInAnyOrder(999999L, foreignMediaId);
		assertThat(((Number) jsonOf(get(articlePath(articleId))).get("version")).longValue())
				.as("被拒的提审不改变版本").isEqualTo(1);

		HttpResponse<String> fixed = putJson(articlePath(articleId), updateJson(1, "Ready", "ready",
				columnId, "Clean body", List.of("One", "Two")));
		assertThat(fixed.statusCode()).isEqualTo(200);

		HttpResponse<String> submitted = postJson(submissionPath(articleId),
				json(Map.of("expectedVersion", 2, "note", "Now ready")));
		assertThat(submitted.statusCode()).isEqualTo(200);
		assertThat(jsonOf(submitted)).containsEntry("reviewState", "IN_REVIEW");
	}


	@Test
	void theReviewQueueShowsTheFrozenSubmissionNewestFirstAndOnlyForThisSite() throws Exception {
		createSite(NEWS, "Review Site");
		createSite(TRAVEL, "Travel Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, SECOND_EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		addMember(TRAVEL, OTHER_SITE_EDITOR, "EDITOR");
		long columnId = createColumn(NEWS);

		long older = draft(EDITOR, columnId, "Alpha", "alpha");
		login(EDITOR);
		assertThat(postJson(submissionPath(older), json(Map.of("expectedVersion", 1,
				"note", "Older submission"))).statusCode()).isEqualTo(200);
		long newer = draft(SECOND_EDITOR, columnId, "Beta", "beta");
		login(SECOND_EDITOR);
		assertThat(postJson(submissionPath(newer), json(Map.of("expectedVersion", 1,
				"note", "Newer submission"))).statusCode()).isEqualTo(200);
		long stillDraft = draft(EDITOR, columnId, "Gamma", "gamma");

		login(AUDITOR);
		HttpResponse<String> queue = get(queuePath());
		assertThat(queue.statusCode()).isEqualTo(200);
		Map<String, Object> page = jsonOf(queue);
		assertThat(page).containsEntry("total", 2).containsEntry("page", 0);
		List<Map<String, Object>> items = itemsOf(page);
		assertThat(items).extracting(item -> item.get("title")).containsExactly("Beta", "Alpha");
		assertThat(items.get(0)).containsEntry("reviewState", "IN_REVIEW")
				.containsEntry("bodyMarkdown", "The body of Beta");
		assertThat((String) items.get(0).get("bodyHtml")).as("队列项带渲染后的 HTML").isNotBlank();
		assertThat(submissionOf(items.get(0))).containsEntry("note", "Newer submission");

		HttpResponse<String> detail = get(articlePath(newer));
		assertThat(detail.statusCode()).isEqualTo(200);
		assertThat((String) jsonOf(detail).get("bodyHtml"))
				.as("送审详情与队列项是同一份冻结内容").isEqualTo(items.get(0).get("bodyHtml"));

		HttpResponse<String> ascending = get(queuePath() + "?sort=submittedAt");
		assertThat(itemsOf(jsonOf(ascending))).extracting(item -> item.get("title"))
				.containsExactly("Alpha", "Beta");
		HttpResponse<String> byTitle = get(queuePath() + "?sort=title");
		assertThat(itemsOf(jsonOf(byTitle))).extracting(item -> item.get("title"))
				.containsExactly("Alpha", "Beta");
		HttpResponse<String> drafts = get(queuePath() + "?status=DRAFT");
		assertThat(itemsOf(jsonOf(drafts))).extracting(item -> item.get("title"))
				.containsExactly("Gamma");
		assertThat(((Number) jsonOf(get(queuePath() + "?status=DRAFT")).get("total")).longValue())
				.as("显式查询草稿时只返回草稿").isEqualTo(1);
		assertThat(((Number) page.get("total")).longValue()).as("待审队列默认不含草稿").isEqualTo(2);

		assertThat(get(queuePath() + "?sort=unknownField").statusCode()).isEqualTo(400);
		assertThat(jsonOf(get(queuePath() + "?sort=unknownField"))).containsEntry("code",
				"INVALID_REVIEW_QUEUE_QUERY");
		assertThat(get(queuePath() + "?status=PENDING").statusCode()).isEqualTo(400);

		login(ADMIN);
		assertThat(get(queuePath()).statusCode()).as("ADMIN 持 article:readAny，能看队列").isEqualTo(200);

		login(OTHER_SITE_EDITOR);
		assertThat(get(queuePath()).statusCode()).as("他站成员一律 404").isEqualTo(404);
		assertThat(jsonOf(get(queuePath()))).containsEntry("code", "SITE_NOT_FOUND");
	}

	private long draft(String username, long columnId, String title, String slug)
			throws IOException, InterruptedException {
		login(username);
		HttpResponse<String> created = postJson(articlesPath(), json(Map.of(
				"title", title, "slug", slug, "columnId", columnId,
				"bodyMarkdown", "The body of " + title)));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}


	@Test
	void approvingAndRejectingLeaveAppendOnlyRecordsAndSelfReviewIsAlwaysForbidden() throws Exception {
		createSite(NEWS, "Review Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, SECOND_EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS);

		long approved = draft(EDITOR, columnId, "Approve me", "approve-me");
		login(EDITOR);
		assertThat(postJson(submissionPath(approved), json(Map.of("expectedVersion", 1,
				"note", "Opening paragraph rewritten"))).statusCode()).isEqualTo(200);
		HttpResponse<String> approvedResponse = reviewResponse(AUDITOR, approved, 2, "APPROVE", null);
		assertThat(approvedResponse.statusCode()).isEqualTo(200);
		assertThat(jsonOf(approvedResponse)).containsEntry("reviewState", "APPROVED")
				.containsEntry("version", 3);

		HttpResponse<String> approveAgain = reviewResponse(AUDITOR, approved, 3, "APPROVE", null);
		assertThat(approveAgain.statusCode()).as("已通过的内容不再处于待审").isEqualTo(409);
		assertThat(jsonOf(approveAgain)).containsEntry("code", "ARTICLE_REVIEW_STATE_CONFLICT");

		long rejected = draft(SECOND_EDITOR, columnId, "Reject me", "reject-me");
		login(SECOND_EDITOR);
		assertThat(postJson(submissionPath(rejected), json(Map.of("expectedVersion", 1,
				"note", "Second submission"))).statusCode()).isEqualTo(200);
		HttpResponse<String> noReason = reviewResponse(AUDITOR, rejected, 2, "REJECT", null);
		assertThat(noReason.statusCode()).as("打回必须写理由").isEqualTo(400);
		assertThat(jsonOf(noReason).get("errors").toString()).contains("REASON_REQUIRED");
		HttpResponse<String> rejectedResponse = reviewResponse(AUDITOR, rejected, 2, "REJECT",
				"The third paragraph is unsupported");
		assertThat(rejectedResponse.statusCode()).isEqualTo(200);
		assertThat(jsonOf(rejectedResponse)).containsEntry("reviewState", "REJECTED")
				.containsEntry("version", 3);

		login(SECOND_EDITOR);
		HttpResponse<String> editedAfterReject = putJson(articlePath(rejected),
				updateJson(3, "Reject me", "reject-me", columnId, "Now supported"));
		assertThat(editedAfterReject.statusCode()).isEqualTo(200);
		assertThat(jsonOf(editedAfterReject)).as("被打回的内容编辑后回到草稿")
				.containsEntry("reviewState", "DRAFT").containsEntry("version", 4);

		login(AUDITOR);
		HttpResponse<String> approvedRecords = get(reviewsPath(approved));
		assertThat(approvedRecords.statusCode()).isEqualTo(200);
		List<Map<String, Object>> records = jsonArrayOf(approvedRecords);
		assertThat(records).hasSize(1);
		assertThat(records.get(0)).containsEntry("conclusion", "APPROVE")
				.containsEntry("reviewerName", AUDITOR)
				.containsEntry("submissionNote", "Opening paragraph rewritten");
		assertThat(records.get(0).get("reviewedAt")).isNotNull();
		assertThat(((Number) records.get(0).get("reviewerId")).longValue()).isEqualTo(accountId(AUDITOR));

		HttpResponse<String> rejectedRecords = get(reviewsPath(rejected));
		assertThat(jsonArrayOf(rejectedRecords)).singleElement().satisfies(record -> assertThat(record)
				.containsEntry("conclusion", "REJECT")
				.containsEntry("reason", "The third paragraph is unsupported")
				.containsEntry("submissionNote", "Second submission"));

		login(EDITOR);
		assertThat(get(reviewsPath(approved)).statusCode()).as("EDITOR 持 reviewRecord:read").isEqualTo(200);
		assertThat(putJson(reviewsPath(approved), "{}").statusCode()).as("审核留痕只增不改").isEqualTo(405);
		assertThat(delete(reviewsPath(approved)).statusCode()).as("审核留痕没有删除接口").isEqualTo(405);

		long editorOwn = draft(EDITOR, columnId, "Self review", "self-review");
		login(EDITOR);
		assertThat(postJson(submissionPath(editorOwn), json(Map.of("expectedVersion", 1))).statusCode())
				.isEqualTo(200);
		assertThat(reviewResponse(EDITOR, editorOwn, 2, "APPROVE", null).statusCode())
				.as("EDITOR 不持 article:approve").isEqualTo(403);
		assertThat(reviewResponse(ADMIN, editorOwn, 2, "APPROVE", null).statusCode())
				.as("ADMIN 的种子映射不含 approve/reject").isEqualTo(403);
		assertThat(reviewResponse(ADMIN, editorOwn, 2, "REJECT", "not mine").statusCode()).isEqualTo(403);

		loginAsSuperAdmin();
		long editorRoleId = jdbc.queryForObject("select role.id from rbac_role role join site on site.id = role.site_id "
				+ "where site.site_code = ? and role.code = 'EDITOR'", Long.class, NEWS);
		assertThat(putJson("/api/admin/sites/" + NEWS + "/roles/" + editorRoleId, json(Map.of(
				"expectedVersion", 0, "name", "EDITOR", "permissions",
				List.of("article:create", "article:update", "article:submit", "article:withdrawSubmission",
						"article:readAny", "article:approve", "article:reject", "tag:attach",
						"media:upload", "media:readAny", "revision:readHistory", "reviewRecord:read"))))
				.statusCode()).isEqualTo(200);
		login(EDITOR);
		HttpResponse<String> selfReview = reviewResponse(EDITOR, editorOwn, 2, "APPROVE", null);
		assertThat(selfReview.statusCode()).as("即便 EDITOR 被授予 approve，自审自批仍被硬拒").isEqualTo(403);
		assertThat(jsonOf(selfReview)).containsEntry("code", "SELF_REVIEW_FORBIDDEN");
		assertThat(jsonArrayOf(get(reviewsPath(editorOwn)))).as("被拒的自审不写留痕").isEmpty();
		assertThat(((Number) jsonOf(get(articlePath(editorOwn))).get("version")).longValue())
				.isEqualTo(2);
	}

	@Test
	void theSecondReviewerOfTheSameContentGetsAConflictCarryingTheMovedVersion() throws Exception {
		createSite(NEWS, "Review Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		addMember(NEWS, SECOND_AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS);

		long articleId = draft(EDITOR, columnId, "Race", "race");
		login(EDITOR);
		assertThat(postJson(submissionPath(articleId), json(Map.of("expectedVersion", 1))).statusCode())
				.isEqualTo(200);

		assertThat(reviewResponse(AUDITOR, articleId, 2, "APPROVE", null).statusCode()).isEqualTo(200);
		HttpResponse<String> stale = reviewResponse(SECOND_AUDITOR, articleId, 2, "REJECT",
				"Too late");
		assertThat(stale.statusCode()).isEqualTo(409);
		Map<String, Object> problem = jsonOf(stale);
		assertThat(problem).containsEntry("code", "ARTICLE_VERSION_CONFLICT")
				.containsEntry("lastModifiedBy", AUDITOR);
		assertThat(((Number) problem.get("currentVersion")).longValue())
				.as("版本已因他人审核而前进").isEqualTo(3);
	}

	@Test
	void publicationAndWithdrawalCreateSearchSubmissionOutboxItems() throws Exception {
		createSite(NEWS, "Review Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS);
		login(ADMIN);
		assertThat(putJson("/api/admin/sites/" + NEWS + "/config/sitePublicBaseUrl",
				json(Map.of("expectedVersion", 0, "value", "https://review.example.test")))
				.statusCode()).isEqualTo(200);

		long articleId = draft(EDITOR, columnId, "Search submission", "search-submission");
		login(EDITOR);
		assertThat(postJson(submissionPath(articleId), json(Map.of("expectedVersion", 1)))
				.statusCode()).isEqualTo(200);
		assertThat(reviewResponse(AUDITOR, articleId, 2, "APPROVE", null).statusCode()).isEqualTo(200);
		login(ADMIN);
		assertThat(postJson(articlePath(articleId) + "/withdrawal",
				json(Map.of("expectedVersion", 3, "reason", "Remove from search results")))
				.statusCode()).isEqualTo(200);

		List<Map<String, Object>> submissions = jdbc.queryForList("""
				select engine_code, change_type, state, public_url
				  from search_submission_outbox
				 where site_code = ?
				 order by source_version
				""", NEWS);
		assertThat(submissions).extracting(row -> row.get("engine_code"))
				.containsExactly("indexnow", "indexnow");
		assertThat(submissions).extracting(row -> row.get("change_type"))
				.containsExactly("UPSERT", "REMOVE");
		assertThat(submissions).extracting(row -> row.get("state"))
				.containsOnly("PENDING");
		assertThat(submissions).extracting(row -> row.get("public_url"))
				.containsOnly("https://review.example.test/articles/search-submission");
	}

	private HttpResponse<String> reviewResponse(String username, long articleId, long expectedVersion,
			String decision, String reason) throws IOException, InterruptedException {
		login(username);
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("expectedVersion", expectedVersion);
		body.put("decision", decision);
		if (reason != null) {
			body.put("reason", reason);
		}
		return postJson(reviewsPath(articleId), json(body));
	}

	private long accountId(String username) {
		return jdbc.queryForObject("select id from staff_account where username = ?", Long.class, username);
	}

	// ---- helpers ----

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

	private long createColumn(String siteCode) throws IOException, InterruptedException {
		login(ADMIN);
		HttpResponse<String> created = postJson("/api/admin/sites/" + siteCode + "/columns",
				json(Map.of("code", "news", "name", "News", "sortOrder", 10)));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private long draftWithColumn(String username, long columnId) throws IOException, InterruptedException {
		login(username);
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("title", "Under review");
		body.put("slug", "under-review");
		body.put("columnId", columnId);
		body.put("summary", "The summary");
		body.put("bodyMarkdown", "The body");
		HttpResponse<String> created = postJson(articlesPath(), json(body));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private String updateJson(long expectedVersion, String title, String slug, long columnId, String body) {
		return updateJson(expectedVersion, title, slug, columnId, body, null);
	}

	private String updateJson(long expectedVersion, String title, String slug, long columnId, String body,
			List<String> tags) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("expectedVersion", expectedVersion);
		payload.put("title", title);
		payload.put("slug", slug);
		payload.put("columnId", columnId);
		payload.put("summary", "The summary");
		payload.put("bodyMarkdown", body);
		if (tags != null) {
			payload.put("tagNames", tags);
		}
		return json(payload);
	}

	private String articlesPath() {
		return "/api/admin/sites/" + NEWS + "/articles";
	}

	private String articlePath(long articleId) {
		return articlesPath() + "/" + articleId;
	}

	private String submissionPath(long articleId) {
		return articlePath(articleId) + "/submission";
	}

	private String withdrawalPath(long articleId) {
		return submissionPath(articleId) + "/withdrawal";
	}

	private String reviewsPath(long articleId) {
		return articlePath(articleId) + "/reviews";
	}

	private String queuePath() {
		return "/api/admin/sites/" + NEWS + "/review-queue";
	}

	private long insertMedia(String siteCode, String type) {
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long uploader = jdbc.queryForObject("select min(id) from staff_account", Long.class);
		return jdbc.queryForObject("insert into media_asset (site_id, type, original_filename,"
				+ " relative_address, thumbnail_relative_address, size_bytes, uploader_id, uploaded_at)"
				+ " values (?, ?, 'image.' || ?, ?, ?, 128, ?, now()) returning id", Long.class,
				siteId, type.toUpperCase(java.util.Locale.ROOT), type,
				siteCode + "/2026/01/asset-" + siteCode + "." + type,
				siteCode + "/2026/01/asset-thumb-" + siteCode + ".jpg", uploader);
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> itemsOf(Map<String, Object> page) {
		return (List<Map<String, Object>>) page.get("items");
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> problemsOf(Map<String, Object> problem) {
		return (List<Map<String, Object>>) problem.get("problems");
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> submissionOf(Map<String, Object> article) {
		return (Map<String, Object>) article.get("submission");
	}

	private String json(Map<String, Object> payload) {
		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		}
	}
}
