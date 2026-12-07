package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.article.domain.repository.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.value.DueScheduledPublication;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.repository.PublishedArticleRepository;
import cn.tripcrm.cms.server.article.domain.repository.ReviewRecordRepository;
import cn.tripcrm.cms.server.article.domain.repository.ScheduledPublicationRepository;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * 预约发布的补偿与执行（ADR-0006）：每一轮在同一事务里用 FOR UPDATE SKIP LOCKED 领走到期项，
 * 因此多实例并发轮询只会执行一次；判据是 publish_at <= now，停机错过的预约在恢复后的第一轮立即补发。
 *
 * <p>到期时文章已撤回或站点已停用：作废预约、清空时间并留痕，不报错、不重试。
 * 成功执行时线上版本冻结与 PUBLISH 留痕在同一事务里落库，发布时刻就是这一轮的实际时间。
 */
@Service
public class ScheduledPublicationPublisher {

	private final ScheduledPublicationRepository schedules;
	private final ArticleRepository articles;
	private final PublishedArticleRepository publishedArticles;
	private final ReviewRecordRepository reviewRecords;
	private final SiteRepository sites;
	private final ArticleSearchSubmissionRecorder searchSubmissions;
	private final Clock clock;

	public ScheduledPublicationPublisher(ScheduledPublicationRepository schedules, ArticleRepository articles,
			PublishedArticleRepository publishedArticles, ReviewRecordRepository reviewRecords,
			SiteRepository sites, ArticleSearchSubmissionRecorder searchSubmissions, Clock clock) {
		this.schedules = schedules;
		this.articles = articles;
		this.publishedArticles = publishedArticles;
		this.reviewRecords = reviewRecords;
		this.sites = sites;
		this.searchSubmissions = searchSubmissions;
		this.clock = clock;
	}

	/** 处理所有到期预约，返回真正发布的数量；作废的预约不计入。 */
	@Transactional
	public int publishDue() {
		Instant now = Instant.now(clock);
		List<DueScheduledPublication> due = schedules.claimDue(now);
		int published = 0;
		for (DueScheduledPublication item : due) {
			if (publishOrVoid(item, now)) {
				published++;
			}
		}
		return published;
	}

	private boolean publishOrVoid(DueScheduledPublication item, Instant now) {
		LoadedArticle loaded = articles.findInSite(item.siteId(), item.articleId()).orElse(null);
		if (loaded == null) {
			return false;
		}
		Site site = sites.findAllByIds(List.of(item.siteId())).stream().findFirst().orElse(null);
		if (site == null || !site.enabled()) {
			voidSchedule(loaded, now, "The site was disabled before the scheduled publication time.");
			return false;
		}
		// 撤回会把这份内容退回草稿但保留预约时间，到期时在这里统一作废（ADR-0006）。
		// 反过来，"已撤回后又被预约通过"的 Revision 仍是 APPROVED，应当正常上线（WITHDRAWN -> PUBLISHED）。
		if (!loaded.readyForScheduledPublication()) {
			voidSchedule(loaded, now, "The article was withdrawn before the scheduled publication time.");
			return false;
		}

		long expected = loaded.article().version();
		LoadedArticle.ReviewOutcome outcome = loaded.publishDueSchedule(now);
		articles.transition(outcome.updated().article(), outcome.updated().revision(), expected);
		publishedArticles.publish(outcome.publishedVersion());
		reviewRecords.append(outcome.record());
		searchSubmissions.published(site, outcome.updated().article());
		return true;
	}

	private void voidSchedule(LoadedArticle loaded, Instant now, String reason) {
		long expected = loaded.article().version();
		LoadedArticle.TransitionWithRecord outcome = loaded.voidDueSchedule(reason, now);
		articles.transition(outcome.updated().article(), outcome.updated().revision(), expected);
		reviewRecords.append(outcome.record());
	}
}
