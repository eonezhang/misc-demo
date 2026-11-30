package cn.tripcrm.cms.server.wechat.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.wechat.domain.WechatAccount;
import cn.tripcrm.cms.server.wechat.domain.WechatArticleLink;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishStatus;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncJobState;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 领域不变式：版本守卫、状态推导与重试链。 */
class WechatDomainTest {

	private static final Instant NOW = Instant.parse("2026-11-30T10:00:00Z");

	@Test
	void accountRejectsStaleVersionAndInvalidCommentCombination() {
		WechatAccount account = WechatAccount.create(1L, NOW);
		assertThatThrownBy(() -> account.revise(true, "编辑部", false, false, 7L, 9L, NOW))
				.isInstanceOf(BusinessException.class)
				.satisfies(failure -> assertThat(((BusinessException) failure).errorCode())
						.isEqualTo(WechatErrorCode.WECHAT_SETTINGS_VERSION_CONFLICT));

		assertThatThrownBy(() -> account.revise(true, "编辑部", false, true, 0L, 9L, NOW))
				.isInstanceOf(BusinessException.class)
				.satisfies(failure -> assertThat(((BusinessException) failure).fieldViolations())
						.anyMatch(violation -> violation.field().equals("onlyFansCanComment")));
	}

	@Test
	void accountReviseAdvancesVersionAndTrimsAuthor() {
		WechatAccount revised = WechatAccount.create(1L, NOW)
				.revise(true, "  编辑部  ", true, true, 0L, 9L, NOW.plusSeconds(1));
		assertThat(revised.version()).isEqualTo(1);
		assertThat(revised.defaultAuthor()).isEqualTo("编辑部");
		assertThat(revised.updatedBy()).isEqualTo(9L);
	}

	@Test
	void linkStateFollowsRemoteIdentityAndPublishStatus() {
		WechatArticleLink fresh = WechatArticleLink.create(1L, 100L, NOW);
		assertThat(fresh.state().name()).isEqualTo("NOT_SYNCED");

		WechatArticleLink synced = fresh.markDraftSynced("MEDIA-1", 3L, "hash", NOW.minusSeconds(30), NOW);
		assertThat(synced.state().name()).isEqualTo("DRAFT_SYNCED");
		assertThat(synced.outOfDate(3L)).isFalse();
		assertThat(synced.outOfDate(4L)).isTrue();
		assertThat(synced.remoteModified(NOW.minusSeconds(30))).isFalse();
		assertThat(synced.remoteModified(NOW)).isTrue();
		assertThat(synced.remoteModified(null)).isFalse();
		assertThat(fresh.remoteModified(NOW)).isTrue();

		WechatArticleLink publishing = synced.markPublishSubmitted("PUB-1", NOW);
		assertThat(publishing.state().name()).isEqualTo("PUBLISHING");
		assertThat(publishing.publishId()).isEqualTo("PUB-1");
		assertThat(publishing.publicationPending()).isTrue();

		WechatArticleLink published = publishing.markPublished("ARTICLE-1", "https://mp.weixin.qq.com/s/x",
				WechatPublishStatus.PUBLISHED, NOW.plusSeconds(5));
		assertThat(published.state().name()).isEqualTo("PUBLISHED");
		assertThat(published.publishCheckedAt()).isEqualTo(NOW.plusSeconds(5));
		assertThat(published.publicationPending()).isFalse();
		assertThat(published.draftDeletable()).isFalse();
		assertThat(published.markDraftDeleted(NOW).state().name()).isEqualTo("PUBLISHED");
	}

	@Test
	void jobCanOnlyBeRetriedFromFailureOrUnknownAndKeepsAuditChain() {
		WechatSyncJob job = WechatSyncJob.create(1L, 100L, WechatSyncOperation.SYNC_DRAFT,
				"article:100:SYNC_DRAFT", 9L, NOW);
		assertThatThrownBy(() -> job.fail("X", "y", NOW)).isInstanceOf(IllegalStateException.class);

		WechatSyncJob running = markRunningForTest(job, NOW, NOW.plusSeconds(60));
		WechatSyncJob failed = running.fail("WECHAT_CONTENT_INVALID", "内容无效", NOW);
		WechatSyncJob retry = failed.retry(10L, NOW.plusSeconds(1));
		assertThat(retry.state()).isEqualTo(WechatSyncJobState.PENDING);
		assertThat(retry.retryOfJobId()).isEqualTo(running.id());
		assertThat(retry.createdBy()).isEqualTo(10L);
	}

	private static WechatSyncJob markRunningForTest(WechatSyncJob job, Instant at, Instant lease) {
		long id = job.id() == null ? 500L : job.id();
		return new WechatSyncJob(id, job.siteId(), job.articleId(), job.operation(), job.dedupeKey(),
				WechatSyncJobState.RUNNING, job.attempts() + 1, lease, job.nextAttemptAt(), job.retryOfJobId(),
				job.remoteMediaId(), job.remoteArticleId(), job.remoteUrl(), job.importedArticleId(),
				job.publishStatus(), job.confirmOverwriteRemote(), job.errorCode(), job.errorMessage(),
				job.createdBy(), job.createdAt(), at, null);
	}
}
