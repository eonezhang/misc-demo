package cn.tripcrm.cms.server.article;

import cn.tripcrm.cms.server.article.application.write.ScheduledPublicationPublisher;
import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import cn.tripcrm.cms.server.support.MutableClock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 11 验收项（HTTP 主接缝 + 可拨动的 Clock 与轮询入口）：
 * 带预约时间的认可在到期前不产生线上内容、预约窗口与合法区间、到点发布与 PUBLISH 留痕、
 * 并发轮询只发布一次、停机补发、撤回/停用站点/主动作废三条作废路径、以及改站点时区不移动触发瞬时。
 * 绝不 sleep：时间由 {@link MutableClock} 向前拨，轮询入口由测试直接调用。
 */
@TestPropertySource(properties = {
		"cms.search-submission.engines.indexnow.enabled=true",
		"cms.search-submission.engines.indexnow.sites.sch-news.enabled=true",
		"cms.search-submission.engines.indexnow.sites.sch-news.settings.key=test-indexnow-key"
})
@Execution(ExecutionMode.SAME_THREAD)
class ScheduledPublicationApiTest extends HttpApiSeamTest {

	private static final String SITE = "sch-news";
	private static final String ADMIN = "sch-admin";
	private static final String EDITOR = "sch-editor";
	private static final String AUDITOR = "sch-auditor";
	private static final String MEMBER_PASSWORD = "MemberPassword123";
	private static final Instant CLOCK_START = Instant.parse("2026-01-01T00:00:00Z");

	@TestConfiguration
	static class MutableClockConfiguration {

		@Bean
		@Primary
		Clock testClock() {
			return new MutableClock(CLOCK_START);
		}
	}

	@Autowired
	private PasswordHasher passwordHasher;

	@Autowired
	private Clock clock;

	@Autowired
	private ScheduledPublicationPublisher scheduledPublications;

	@Test
	void approvingWithAFutureTimeKeepsTheContentOffTheSiteUntilTheClockReachesIt() throws Exception {
		Instant scheduled = clock.instant().plus(Duration.ofHours(2));
		long articleId = createScheduledArticle("future-post", scheduled);
		login(ADMIN);
		assertThat(putJson(configPath("sitePublicBaseUrl"),
				updateJson(0, "\"https://scheduled.example.test\"" )).statusCode()).isEqualTo(200);

		HttpResponse<String> approved = get(articlePath(articleId));
		assertThat(approved.statusCode()).isEqualTo(200);
		Map<String, Object> body = jsonOf(approved);
		assertThat(body).containsEntry("reviewState", "APPROVED")
				.containsEntry("publicationState", "NOT_PUBLISHED")
				.containsEntry("version", 3);
		assertThat(Instant.parse((String) body.get("publishAt"))).isEqualTo(scheduled);
		assertThat(publicArticle("future-post").statusCode()).as("到期前前台仍是 404").isEqualTo(404);
		assertThat(publishedVersionCount(articleId)).isZero();

		Instant stored = jdbc.queryForObject(
				"select publish_at from article_revision where article_id = ?",
				java.sql.Timestamp.class, articleId).toInstant();
		assertThat(stored).as("预约时间以 UTC 瞬时挂在被认可的 Revision 上").isEqualTo(scheduled);

		advanceTo(scheduled.minusSeconds(1));
		assertThat(scheduledPublications.publishDue()).as("未到期的一轮不发布").isZero();
		assertThat(publicArticle("future-post").statusCode()).isEqualTo(404);

		advanceTo(scheduled);
		assertThat(scheduledPublications.publishDue()).isEqualTo(1);
		HttpResponse<String> published = publicArticle("future-post");
		assertThat(published.statusCode()).isEqualTo(200);
		assertThat(Instant.parse((String) jsonOf(published).get("publishedAt"))).isEqualTo(scheduled);

		assertThat(publishedVersionCount(articleId)).isEqualTo(1);
		assertThat(publishedAtOf(articleId)).isEqualTo(scheduled);
		assertThat(jsonOf(get(articlePath(articleId)))).containsEntry("publicationState", "PUBLISHED")
				.containsEntry("reviewState", "APPROVED");
		assertThat(jsonOf(get(articlePath(articleId))).get("publishAt")).isNull();

		Map<String, Object> publicationRecord = jdbc.queryForMap(
				"select conclusion, reviewed_at from review_record where article_id = ?"
						+ " order by reviewed_at desc, id desc limit 1", articleId);
		assertThat(publicationRecord.get("conclusion")).isEqualTo("PUBLISH");
		assertThat(((java.sql.Timestamp) publicationRecord.get("reviewed_at")).toInstant())
				.as("留痕记录真正的发布时刻").isEqualTo(scheduled);
		Map<String, Object> searchSubmission = jdbc.queryForMap("""
				select engine_code, change_type, state, public_url
				  from search_submission_outbox
				 where site_code = ?
				   and source_type = 'ARTICLE'
				   and source_id = ?
				""", SITE, articleId);
		assertThat(searchSubmission)
				.containsEntry("engine_code", "indexnow")
				.containsEntry("change_type", "UPSERT")
				.containsEntry("state", "PENDING")
				.containsEntry("public_url", "https://scheduled.example.test/articles/future-post");
	}

	@Test
	void theScheduleWindowRejectsTooSoonAndTooFarWithTheLegalRange() throws Exception {
		long articleId = draftArticle("window-post");
		submit(articleId, 1);
		Instant now = clock.instant();

		HttpResponse<String> tooSoon = approve(articleId, 2, now.plusSeconds(60).toString());
		assertThat(tooSoon.statusCode()).isEqualTo(400);
		Map<String, Object> tooSoonBody = jsonOf(tooSoon);
		assertThat(tooSoonBody).containsEntry("code", "SCHEDULED_PUBLICATION_OUT_OF_WINDOW");
		assertThat(tooSoonBody.get("earliest")).isNotNull();
		assertThat(tooSoonBody.get("latest")).isNotNull();
		assertThat((String) tooSoonBody.get("detail"))
				.contains(tooSoonBody.get("earliest").toString())
				.contains(tooSoonBody.get("latest").toString());

		HttpResponse<String> tooSoonEn = postJsonWithAcceptLanguage(reviewPath(articleId),
				json(Map.of("expectedVersion", 2, "decision", "APPROVE",
						"publishAt", now.plusSeconds(60).toString())),
				"en");
		assertThat(tooSoonEn.statusCode()).isEqualTo(400);
		assertThat((String) jsonOf(tooSoonEn).get("detail")).contains("between");

		HttpResponse<String> tooFar = approve(articleId, 2, now.plus(Duration.ofDays(91)).toString());
		assertThat(tooFar.statusCode()).isEqualTo(400);
		assertThat(jsonOf(tooFar)).containsEntry("code", "SCHEDULED_PUBLICATION_OUT_OF_WINDOW");

		HttpResponse<String> malformed = approve(articleId, 2, "next-tuesday");
		assertThat(malformed.statusCode()).isEqualTo(400);
		assertThat(jsonOf(malformed).get("errors").toString()).contains("PUBLISH_AT_INVALID_FORMAT");

		assertThat(jsonOf(get(articlePath(articleId))))
				.as("被拒的预约不改变审核状态或版本").containsEntry("reviewState", "IN_REVIEW")
				.containsEntry("version", 2);
		assertThat(jsonOf(get(articlePath(articleId))).get("publishAt")).isNull();

		Instant boundary = now.plus(Duration.ofMinutes(2));
		assertThat(approve(articleId, 2, boundary.toString()).statusCode())
				.as("恰好 +2 分钟仍在合法区间内").isEqualTo(200);
		assertThat(Instant.parse((String) jsonOf(get(articlePath(articleId))).get("publishAt")))
				.isEqualTo(boundary);
	}

	@Test
	void changingTheSiteTimezoneNeverMovesAnAlreadyScheduledInstant() throws Exception {
		Instant scheduled = clock.instant().plus(Duration.ofHours(3));
		long articleId = createScheduledArticle("timezone-post", scheduled);

		login(ADMIN);
		assertThat(putJson(configPath("timezone"), updateJson(0, "\"Asia/Shanghai\""))
				.statusCode()).isEqualTo(200);
		assertThat(storedPublishAt(articleId)).isEqualTo(scheduled);

		login(ADMIN);
		assertThat(putJson(configPath("timezone"), updateJson(1, "\"America/New_York\""))
				.statusCode()).isEqualTo(200);
		assertThat(storedPublishAt(articleId))
				.as("改时区只改展示口径，不移动已存预约的瞬时").isEqualTo(scheduled);

		advanceTo(scheduled.minusSeconds(1));
		assertThat(scheduledPublications.publishDue()).isZero();
		assertThat(publicArticle("timezone-post").statusCode()).isEqualTo(404);

		advanceTo(scheduled);
		assertThat(scheduledPublications.publishDue()).isEqualTo(1);
		assertThat(publicArticle("timezone-post").statusCode()).isEqualTo(200);
	}

	@Test
	void twoConcurrentPollsPublishTheSameDueContentExactlyOnce() throws Exception {
		Instant scheduled = clock.instant().plus(Duration.ofMinutes(5));
		long articleId = createScheduledArticle("concurrent-post", scheduled);
		advanceTo(scheduled);

		ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor();
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		try {
			Future<Integer> first = workers.submit(() -> awaitAndPublish(ready, start));
			Future<Integer> second = workers.submit(() -> awaitAndPublish(ready, start));
			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			int published = first.get(20, TimeUnit.SECONDS) + second.get(20, TimeUnit.SECONDS);
			assertThat(published).as("两个并行轮询只让内容上线一次").isEqualTo(1);
		} finally {
			workers.shutdownNow();
		}

		assertThat(publishedVersionCount(articleId)).as("不产生重复的线上版本").isEqualTo(1);
		assertThat(recordCount(articleId, "PUBLISH")).as("不产生重复的发布留痕").isEqualTo(1);
		assertThat(publicArticle("concurrent-post").statusCode()).isEqualTo(200);
	}

	@Test
	void aScheduleMissedDuringDowntimeIsPublishedImmediatelyOnTheNextPoll() throws Exception {
		Instant scheduled = clock.instant().plus(Duration.ofHours(2));
		long articleId = createScheduledArticle("catch-up-post", scheduled);

		// 模拟应用停机数小时：Clock 一下跨过预约时间，下一次轮询必须立即补发而不是等下一个窗口。
		advanceTo(scheduled.plus(Duration.ofHours(5)));
		Instant catchUp = clock.instant();
		assertThat(scheduledPublications.publishDue()).isEqualTo(1);

		assertThat(publicArticle("catch-up-post").statusCode()).isEqualTo(200);
		assertThat(publishedAtOf(articleId)).as("发布时间是真正执行补发的时刻").isEqualTo(catchUp);
		Map<String, Object> record = lastRecord(articleId);
		assertThat(record.get("conclusion")).isEqualTo("PUBLISH");
		assertThat(((java.sql.Timestamp) record.get("reviewed_at")).toInstant()).isEqualTo(catchUp);
	}

	@Test
	void scheduledRepublicationKeepsTheOldVersionLiveAndReplacesItOnlyAtDue() throws Exception {
		Instant scheduled = clock.instant().plus(Duration.ofHours(1));
		createSite();
		long columnId = createColumn();
		long articleId = draftArticle("republish-post", columnId);
		submitAndApproveImmediately(articleId);
		assertThat((String) jsonOf(publicArticle("republish-post")).get("bodyHtml")).contains("Body of republish-post");

		login(EDITOR);
		assertThat(putJson(articlePath(articleId), updateJson(3, "Republished", "republish-post", columnId,
				"New body after review")).statusCode()).isEqualTo(200);
		submit(articleId, 4);
		assertThat(approve(articleId, 5, scheduled.toString()).statusCode()).isEqualTo(200);
		assertThat((String) jsonOf(publicArticle("republish-post")).get("bodyHtml"))
				.as("到期前读者读到的仍是上一版").contains("Body of republish-post")
				.doesNotContain("New body after review");

		advanceTo(scheduled);
		assertThat(scheduledPublications.publishDue()).isEqualTo(1);
		assertThat((String) jsonOf(publicArticle("republish-post")).get("bodyHtml"))
				.as("到期后新版本替换线上版本").contains("New body after review");
		assertThat(publishedVersionCount(articleId)).isEqualTo(2);
	}

	@Test
	void afterAScheduledPublicationGoesLiveTheArticleStaysReadableAndEditable() throws Exception {
		Instant scheduled = clock.instant().plus(Duration.ofHours(1));
		createSite();
		long columnId = createColumn();
		long articleId = draftArticle("live-then-edit", columnId);
		submitAndApproveImmediately(articleId);

		login(EDITOR);
		assertThat(putJson(articlePath(articleId),
				updateJson(3, "Second version", "live-then-edit", columnId, "Second body")).statusCode())
				.isEqualTo(200);
		submit(articleId, 4);
		assertThat(approve(articleId, 5, scheduled.toString()).statusCode()).isEqualTo(200);

		advanceTo(scheduled);
		assertThat(scheduledPublications.publishDue()).isEqualTo(1);

		login(EDITOR);
		assertThat(get(articlePath(articleId)).statusCode()).as("预约内容上线后后台详情仍可读").isEqualTo(200);
		HttpResponse<String> edited = putJson(articlePath(articleId),
				updateJson(7, "Edited after going live", "live-then-edit", columnId, "Body after going live"));
		assertThat(edited.statusCode()).isEqualTo(200);
		assertThat(jsonOf(edited)).containsEntry("version", 8).containsEntry("reviewState", "DRAFT")
				.containsEntry("publicationState", "PUBLISHED");

		HttpResponse<String> editedAgain = putJson(articlePath(articleId),
				updateJson(8, "Edited twice after going live", "live-then-edit", columnId, "Second edit body"));
		assertThat(editedAgain.statusCode()).as("上线后的连续编辑不再版本冲突").isEqualTo(200);
		assertThat(jsonOf(editedAgain)).containsEntry("version", 9);

		Map<String, Object> versions = jdbc.queryForMap("select a.version as article_version,"
				+ " r.version as revision_version from article a"
				+ " join article_revision r on r.article_id = a.id and r.active where a.id = ?", articleId);
		assertThat(versions).as("文章版本与活动 Revision 版本始终保持同步")
				.containsEntry("article_version", 9L).containsEntry("revision_version", 9L);
		assertThat((String) jsonOf(publicArticle("live-then-edit")).get("bodyHtml"))
				.as("编辑下一版不改变线上内容").contains("Second body")
				.doesNotContain("Body after going live");
	}

	@Test
	void aWithdrawnArticleCanBeScheduledForReapprovalAndGoesLiveAtDue() throws Exception {
		Instant scheduled = clock.instant().plus(Duration.ofHours(1));
		createSite();
		long columnId = createColumn();
		long articleId = draftArticle("rescheduled-after-withdrawal", columnId);
		submitAndApproveImmediately(articleId);

		login(AUDITOR);
		assertThat(postJson(withdrawalPath(articleId), json(Map.of("expectedVersion", 3,
				"reason", "Take it down for now"))).statusCode()).isEqualTo(200);
		submit(articleId, 4);
		assertThat(approve(articleId, 5, scheduled.toString()).statusCode()).isEqualTo(200);
		assertThat(jsonOf(get(articlePath(articleId)))).containsEntry("publicationState", "WITHDRAWN")
				.containsEntry("reviewState", "APPROVED");
		assertThat(publicArticle("rescheduled-after-withdrawal").statusCode()).isEqualTo(404);

		advanceTo(scheduled);
		assertThat(scheduledPublications.publishDue()).isEqualTo(1);
		assertThat(publicArticle("rescheduled-after-withdrawal").statusCode())
				.as("已撤回后重新预约通过的内容到期应上线，而不是被当成撤回作废").isEqualTo(200);
		assertThat(jsonOf(get(articlePath(articleId)))).containsEntry("publicationState", "PUBLISHED");
	}

	@Test
	void withdrawingALiveArticleVoidsItsPendingRepublicationAtDueWithOneRecord() throws Exception {
		Instant scheduled = clock.instant().plus(Duration.ofHours(1));
		createSite();
		long columnId = createColumn();
		long articleId = draftArticle("withdrawn-scheduled", columnId);
		submitAndApproveImmediately(articleId);

		login(EDITOR);
		assertThat(putJson(articlePath(articleId), updateJson(3, "Replacement", "withdrawn-scheduled",
				columnId, "Replacement body")).statusCode()).isEqualTo(200);
		submit(articleId, 4);
		assertThat(approve(articleId, 5, scheduled.toString()).statusCode()).isEqualTo(200);

		login(AUDITOR);
		assertThat(postJson(withdrawalPath(articleId), json(Map.of("expectedVersion", 6,
				"reason", "Article pulled before the replacement went live"))).statusCode()).isEqualTo(200);
		assertThat(publicArticle("withdrawn-scheduled").statusCode()).isEqualTo(404);

		advanceTo(scheduled);
		assertThat(scheduledPublications.publishDue()).as("作废不算发布").isZero();

		assertThat(storedPublishAt(articleId)).as("到期时预约时间被清空").isNull();
		Map<String, Object> snapshot = jsonOf(get(articlePath(articleId)));
		assertThat(snapshot).containsEntry("reviewState", "DRAFT")
				.containsEntry("publicationState", "WITHDRAWN");
		assertThat(snapshot.get("publishAt")).isNull();
		assertThat(publishedVersionCount(articleId)).as("没有产生新的线上版本").isEqualTo(1);
		assertThat(publicArticle("withdrawn-scheduled").statusCode()).isEqualTo(404);

		Map<String, Object> voided = lastRecord(articleId);
		assertThat(voided.get("conclusion")).isEqualTo("SCHEDULE_VOIDED");
		assertThat((String) voided.get("reason")).contains("withdrawn");

		assertThat(scheduledPublications.publishDue()).as("作废后不再重试").isZero();
		assertThat(recordCount(articleId, "SCHEDULE_VOIDED")).isEqualTo(1);
	}

	@Test
	void aDisabledSiteVoidsItsSchedulesAtDue() throws Exception {
		Instant scheduled = clock.instant().plus(Duration.ofHours(1));
		long articleId = createScheduledArticle("disabled-site-post", scheduled);

		loginAsSuperAdmin();
		assertThat(patchJson("/api/admin/sites/" + SITE, "{\"enabled\":false}").statusCode())
				.isEqualTo(200);

		advanceTo(scheduled);
		assertThat(scheduledPublications.publishDue()).isZero();

		assertThat(storedPublishAt(articleId)).isNull();
		assertThat(publishedVersionCount(articleId)).isZero();
		Map<String, Object> voided = lastRecord(articleId);
		assertThat(voided.get("conclusion")).isEqualTo("SCHEDULE_VOIDED");
		assertThat((String) voided.get("reason")).contains("site was disabled");
	}

	@Test
	void anApprovedButNotLiveScheduleCanBeVoidedButNeverWithdrawn() throws Exception {
		Instant scheduled = clock.instant().plus(Duration.ofHours(2));
		long articleId = createScheduledArticle("void-post", scheduled);

		login(AUDITOR);
		HttpResponse<String> withdraw = postJson(withdrawalPath(articleId),
				json(Map.of("expectedVersion", 3, "reason", "Not live yet")));
		assertThat(withdraw.statusCode()).as("未上线的已通过内容不提供撤回").isEqualTo(409);
		assertThat(jsonOf(withdraw)).containsEntry("code", "ARTICLE_PUBLICATION_STATE_CONFLICT");

		HttpResponse<String> voided = postJson(articlePath(articleId) + "/scheduled-publication/cancellation",
				json(Map.of("expectedVersion", 3)));
		assertThat(voided.statusCode()).isEqualTo(200);
		Map<String, Object> body = jsonOf(voided);
		assertThat(body).as("作废预约后保留内容、清除提交资格并回到草稿")
				.containsEntry("reviewState", "DRAFT")
				.containsEntry("publicationState", "NOT_PUBLISHED")
				.containsEntry("version", 4);
		assertThat(body.get("publishAt")).isNull();
		assertThat(body.get("submission")).isNull();

		List<Map<String, Object>> records = jsonArrayOf(get(reviewPath(articleId)));
		assertThat(records).extracting(record -> record.get("conclusion"))
				.containsExactly("SCHEDULE_VOIDED", "APPROVE");
		assertThat(publicArticle("void-post").statusCode()).isEqualTo(404);

		advanceTo(scheduled.plus(Duration.ofHours(1)));
		assertThat(scheduledPublications.publishDue()).as("作废的预约不会再触发").isZero();
		assertThat(publicArticle("void-post").statusCode()).isEqualTo(404);
		assertThat(publishedVersionCount(articleId)).isZero();

		login(AUDITOR);
		HttpResponse<String> nothingPending = postJson(articlePath(articleId) + "/scheduled-publication/cancellation",
				json(Map.of("expectedVersion", 4)));
		assertThat(nothingPending.statusCode()).as("没有待作废的预约时拒绝").isEqualTo(409);
		assertThat(jsonOf(nothingPending)).containsEntry("code", "ARTICLE_SCHEDULE_CONFLICT");
	}

	// ---- helpers ----

	private int awaitAndPublish(CountDownLatch ready, CountDownLatch start) throws InterruptedException {
		ready.countDown();
		start.await(10, TimeUnit.SECONDS);
		return scheduledPublications.publishDue();
	}

	private long createScheduledArticle(String slug, Instant publishAt) throws Exception {
		createSite();
		long columnId = createColumn();
		long articleId = draftArticle(slug, columnId);
		submit(articleId, 1);
		HttpResponse<String> approved = approve(articleId, 2, publishAt.toString());
		assertThat(approved.statusCode()).isEqualTo(200);
		assertThat(jsonOf(approved)).containsEntry("reviewState", "APPROVED");
		return articleId;
	}

	private long draftArticle(String slug) throws Exception {
		createSite();
		long columnId = createColumn();
		return draftArticle(slug, columnId);
	}

	private long draftArticle(String slug, long columnId) throws Exception {
		login(EDITOR);
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("title", "Title of " + slug);
		payload.put("slug", slug);
		payload.put("summary", "Summary of " + slug);
		payload.put("columnId", columnId);
		payload.put("bodyMarkdown", "Body of " + slug);
		payload.put("accessPolicy", "FREE");
		HttpResponse<String> created = postJson("/api/admin/sites/" + SITE + "/articles", json(payload));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private void submit(long articleId, long expectedVersion) throws Exception {
		login(EDITOR);
		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", expectedVersion))).statusCode()).isEqualTo(200);
	}

	private void submitAndApproveImmediately(long articleId) throws Exception {
		submit(articleId, 1);
		login(AUDITOR);
		assertThat(postJson(reviewPath(articleId),
				json(Map.of("expectedVersion", 2, "decision", "APPROVE"))).statusCode())
				.isEqualTo(200);
	}

	private String updateJson(long expectedVersion, String title, String slug, long columnId, String body) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("expectedVersion", expectedVersion);
		payload.put("title", title);
		payload.put("slug", slug);
		payload.put("columnId", columnId);
		payload.put("summary", "Updated summary");
		payload.put("bodyMarkdown", body);
		return json(payload);
	}

	private HttpResponse<String> approve(long articleId, long expectedVersion, String publishAt)
			throws Exception {
		login(AUDITOR);
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("expectedVersion", expectedVersion);
		payload.put("decision", "APPROVE");
		payload.put("publishAt", publishAt);
		return postJson(reviewPath(articleId), json(payload));
	}

	private void createSite() throws Exception {
		loginAsSuperAdmin();
		HttpResponse<String> created = postJson("/api/admin/sites",
				json(Map.of("siteCode", SITE, "name", "Scheduling Site")));
		assertThat(created.statusCode()).isEqualTo(201);
		addMember(ADMIN, "ADMIN");
		addMember(EDITOR, "EDITOR");
		addMember(AUDITOR, "AUDITOR");
	}

	private void addMember(String username, String role) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now())", username, passwordHasher.hash(MEMBER_PASSWORD));
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, SITE);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, created_at)"
				+ " values (?, ?, now())", siteId, accountId);
		seedMembershipRole(siteId, accountId, role);
	}

	private long createColumn() throws Exception {
		login(ADMIN);
		HttpResponse<String> created = postJson("/api/admin/sites/" + SITE + "/columns",
				json(Map.of("code", "news", "name", "News", "sortOrder", 10)));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private void loginAsSuperAdmin() throws Exception {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
	}

	private void login(String username) throws Exception {
		assertThat(postJson("/api/admin/login", loginBody(username, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private HttpResponse<String> publicArticle(String slug) throws Exception {
		return get("/api/public/sites/" + SITE + "/articles/" + slug);
	}

	private String articlePath(long articleId) {
		return "/api/admin/sites/" + SITE + "/articles/" + articleId;
	}

	private String reviewPath(long articleId) {
		return articlePath(articleId) + "/reviews";
	}

	private String withdrawalPath(long articleId) {
		return articlePath(articleId) + "/withdrawal";
	}

	private String configPath(String key) {
		return "/api/admin/sites/" + SITE + "/config/" + key;
	}

	private String updateJson(long expectedVersion, String rawJsonValue) {
		return "{\"expectedVersion\":" + expectedVersion + ",\"value\":" + rawJsonValue + "}";
	}

	private void advanceTo(Instant target) {
		Duration delta = Duration.between(clock.instant(), target);
		if (!delta.isNegative() && !delta.isZero()) {
			((MutableClock) clock).advance(delta);
		}
	}

	private Instant storedPublishAt(long articleId) {
		List<java.sql.Timestamp> stored = jdbc.query(
				"select publish_at from article_revision where article_id = ?",
				(rs, row) -> rs.getTimestamp("publish_at"), articleId);
		return stored.isEmpty() || stored.get(0) == null ? null : stored.get(0).toInstant();
	}

	private Instant publishedAtOf(long articleId) {
		return jdbc.queryForObject("select published_at from article where id = ?",
				java.sql.Timestamp.class, articleId).toInstant();
	}

	private int publishedVersionCount(long articleId) {
		return jdbc.queryForObject("select count(*) from published_version where article_id = ?",
				Integer.class, articleId);
	}

	private int recordCount(long articleId, String conclusion) {
		return jdbc.queryForObject("select count(*) from review_record where article_id = ?"
				+ " and conclusion = ?", Integer.class, articleId, conclusion);
	}

	private Map<String, Object> lastRecord(long articleId) {
		return jdbc.queryForMap("select conclusion, reason, reviewed_at from review_record"
				+ " where article_id = ? order by reviewed_at desc, id desc limit 1", articleId);
	}

	private String json(Map<String, Object> payload) {
		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		}
	}
}
