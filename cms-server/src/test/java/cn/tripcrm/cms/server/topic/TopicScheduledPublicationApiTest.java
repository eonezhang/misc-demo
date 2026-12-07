package cn.tripcrm.cms.server.topic;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import cn.tripcrm.cms.server.support.MutableClock;
import cn.tripcrm.cms.server.topic.application.TopicPublicationScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** 专题预约通过 HTTP 建立状态，通过真实调度入口推进时钟观察公开结果。 */
@Execution(ExecutionMode.SAME_THREAD)
class TopicScheduledPublicationApiTest extends HttpApiSeamTest {
	private static final Instant CLOCK_START = Instant.parse("2026-01-01T00:00:00Z");

	@TestConfiguration
	static class MutableClockConfiguration {
		@Bean
		@Primary
		Clock testClock() { return new MutableClock(CLOCK_START); }
	}

	@Autowired
	private PasswordHasher passwordHasher;
	@Autowired
	private Clock clock;
	@Autowired
	private TopicPublicationScheduler scheduler;

	@Test
	void schedulePublishesOnlyAtDueAndCancellationKeepsTheTopicOffline() throws Exception {
		createSite();
		long topicId = readyTopic();
		submit(topicId, 2);
		Instant scheduled = clock.instant().plus(Duration.ofMinutes(5));
		login("topic-auditor");
		HttpResponse<String> approved = postJson(topicPath(topicId) + "/review", review(3, scheduled));
		assertThat(approved.statusCode()).as(approved.body()).isEqualTo(200);
		assertThat(jsonOf(approved)).containsEntry("reviewState", "APPROVED")
				.containsEntry("publicationState", "NOT_PUBLISHED").containsEntry("publishAt", scheduled.toString());
		assertThat(get(publicPath()).statusCode()).isEqualTo(404);

		advanceTo(scheduled.minusSeconds(1));
		assertThat(scheduler.publishDue(clock.instant())).isZero();
		assertThat(get(publicPath()).statusCode()).isEqualTo(404);
		advanceTo(scheduled);
		assertThat(scheduler.publishDue(clock.instant())).isEqualTo(1);
		assertThat(jsonOf(get(publicPath()))).containsEntry("title", "预约专题");
		assertThat(jsonOf(get(publicPath()))).containsEntry("publishedAt", scheduled.toString());
		assertThat(scheduler.publishDue(clock.instant())).isZero();
	}

	@Test
	void tooSoonScheduleDoesNotChangeThePendingRevision() throws Exception {
		createSite();
		long topicId = readyTopic();
		submit(topicId, 2);
		login("topic-auditor");
		HttpResponse<String> rejected = postJson(topicPath(topicId) + "/review",
				review(3, clock.instant().plusSeconds(60)));
		assertThat(rejected.statusCode()).isEqualTo(400);
		assertThat(jsonOf(rejected)).containsEntry("code", "TOPIC_SCHEDULED_PUBLICATION_OUT_OF_WINDOW");
		assertThat(jsonOf(get(topicPath(topicId)))).containsEntry("version", 3)
				.containsEntry("reviewState", "IN_REVIEW");
		assertThat(jsonOf(get(topicPath(topicId))).get("publishAt")).isNull();
	}

	@Test
	void cancelledScheduleCannotLaterBecomePublic() throws Exception {
		createSite();
		long topicId = readyTopic();
		submit(topicId, 2);
		Instant scheduled = clock.instant().plus(Duration.ofMinutes(5));
		login("topic-auditor");
		assertThat(postJson(topicPath(topicId) + "/review", review(3, scheduled)).statusCode()).isEqualTo(200);
		HttpResponse<String> cancelled = delete(topicPath(topicId) + "/schedule?expectedVersion=4");
		assertThat(cancelled.statusCode()).as(cancelled.body()).isEqualTo(200);
		assertThat(jsonOf(cancelled)).containsEntry("reviewState", "DRAFT").containsEntry("version", 5);
		assertThat(jsonOf(cancelled).get("publishAt")).isNull();

		advanceTo(scheduled);
		assertThat(scheduler.publishDue(clock.instant())).isZero();
		assertThat(get(publicPath()).statusCode()).isEqualTo(404);
	}

	@Test
	void concurrentPollsClaimOneScheduledTopicOnlyOnce() throws Exception {
		createSite();
		long topicId = readyTopic();
		submit(topicId, 2);
		Instant scheduled = clock.instant().plus(Duration.ofMinutes(5));
		login("topic-auditor");
		assertThat(postJson(topicPath(topicId) + "/review", review(3, scheduled)).statusCode()).isEqualTo(200);
		advanceTo(scheduled);

		ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor();
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		try {
			Future<Integer> first = workers.submit(() -> publishTogether(ready, start));
			Future<Integer> second = workers.submit(() -> publishTogether(ready, start));
			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			assertThat(first.get(20, TimeUnit.SECONDS) + second.get(20, TimeUnit.SECONDS)).isEqualTo(1);
		} finally {
			workers.shutdownNow();
		}
		assertThat(jdbc.queryForObject("select count(*) from published_topic_version where topic_id=?",
				Integer.class, topicId)).isEqualTo(1);
		assertThat(jdbc.queryForObject("select count(*) from topic_review_record where topic_id=?"
				+ " and conclusion='PUBLISH'", Integer.class, topicId)).isEqualTo(1);
	}

	@Test
	void disabledSiteVoidsDueScheduleWithoutPublishing() throws Exception {
		createSite();
		long topicId = readyTopic();
		submit(topicId, 2);
		Instant scheduled = clock.instant().plus(Duration.ofMinutes(5));
		login("topic-auditor");
		assertThat(postJson(topicPath(topicId) + "/review", review(3, scheduled)).statusCode()).isEqualTo(200);
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode())
				.isEqualTo(200);
		assertThat(patchJson("/api/admin/sites/news", "{\"enabled\":false}").statusCode()).isEqualTo(200);

		advanceTo(scheduled);
		assertThat(scheduler.publishDue(clock.instant())).isZero();
		assertThat(get(publicPath()).statusCode()).isEqualTo(404);
		assertThat(jdbc.queryForObject("select count(*) from published_topic_version where topic_id=?",
				Integer.class, topicId)).isZero();
		assertThat(jdbc.queryForObject("select conclusion from topic_review_record where topic_id=?"
				+ " order by id desc limit 1", String.class, topicId)).isEqualTo("SCHEDULE_VOIDED");
		login("topic-auditor");
		assertThat(jsonOf(get(topicPath(topicId)))).containsEntry("reviewState", "DRAFT");
		assertThat(jsonOf(get(topicPath(topicId))).get("publishAt")).isNull();
	}

	private int publishTogether(CountDownLatch ready, CountDownLatch start) throws InterruptedException {
		ready.countDown();
		start.await(10, TimeUnit.SECONDS);
		return scheduler.publishDue(clock.instant());
	}

	private long readyTopic() throws Exception {
		login("topic-editor");
		long id = ((Number) jsonOf(postJson("/api/admin/sites/news/topics", "{\"title\":\"预约专题\"}"))
				.get("id")).longValue();
		HttpResponse<String> saved = putJson(topicPath(id), """
				{"expectedVersion":1,"title":"预约专题","slug":"scheduled-topic","summary":"到点公开",
				"sections":[{"key":"11111111-1111-4111-8111-111111111111","layout":"SINGLE",
				"primary":{"key":"22222222-2222-4222-8222-222222222222","type":"HERO","title":"预约标题","links":[]}}]}
				""");
		assertThat(saved.statusCode()).as(saved.body()).isEqualTo(200);
		return id;
	}

	private void submit(long id, long version) throws Exception {
		login("topic-editor");
		assertThat(postJson(topicPath(id) + "/submission", "{\"expectedVersion\":" + version + "}")
				.statusCode()).isEqualTo(200);
	}

	private String review(long version, Instant at) {
		return "{\"expectedVersion\":" + version + ",\"decision\":\"APPROVE\",\"publishAt\":\"" + at + "\"}";
	}

	private void createSite() throws Exception {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode())
				.isEqualTo(200);
		assertThat(postJson("/api/admin/sites", "{\"siteCode\":\"news\",\"name\":\"News\"}").statusCode())
				.isEqualTo(201);
		addMember("topic-editor", "EDITOR");
		addMember("topic-auditor", "AUDITOR");
	}

	private void addMember(String username, String role) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now())", username, passwordHasher.hash("MemberPassword123"));
		Long siteId = jdbc.queryForObject("select id from site where site_code = 'news'", Long.class);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class, username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, created_at) values (?, ?, now())", siteId, accountId);
		seedMembershipRole(siteId, accountId, role);
	}

	private void login(String username) throws Exception {
		assertThat(postJson("/api/admin/login", loginBody(username, "MemberPassword123")).statusCode()).isEqualTo(200);
	}

	private String topicPath(long id) { return "/api/admin/sites/news/topics/" + id; }
	private String publicPath() { return "/api/public/sites/news/topics/scheduled-topic"; }

	private void advanceTo(Instant target) {
		Duration delta = Duration.between(clock.instant(), target);
		if (!delta.isNegative() && !delta.isZero()) ((MutableClock) clock).advance(delta);
	}
}
