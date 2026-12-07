package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.article.application.dto.ArticleSnapshot;
import cn.tripcrm.cms.server.article.application.assembler.ArticleSnapshotAssembler;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.repository.PublishedArticleRepository;
import cn.tripcrm.cms.server.article.domain.value.ReviewDecision;
import cn.tripcrm.cms.server.article.domain.value.ReviewReason;
import cn.tripcrm.cms.server.article.domain.repository.ReviewRecordRepository;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.tag.domain.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.function.Function;

/**
 * 认可与打回（工单 09）。认可即触发上线或预约（ADR-0002）。
 *
 * <p>两道独立的闸门：角色必须持有 article:approve / article:reject；即便映射被编辑成持有，
 * 文章聚合仍会拒绝"提交者本人审自己那份内容"（自审自批禁令）。
 * 两人同时审同一份内容时，后者的 expectedVersion 已过期，返回 409 并带上对方推进到的版本。
 */
@Service
public class ArticleReviewService {

	private final SiteContextAuthorizer authorizer;
	private final ArticleTransitionPersistence persistence;
	private final ReviewRecordRepository reviewRecords;
	private final TagRepository tags;
	private final ArticleSnapshotAssembler snapshots;
	private final PublishedArticleRepository publishedArticles;
	private final ArticleSearchSubmissionRecorder searchSubmissions;
	private final Clock clock;

	public ArticleReviewService(SiteContextAuthorizer authorizer, ArticleTransitionPersistence persistence,
			ReviewRecordRepository reviewRecords, TagRepository tags, ArticleSnapshotAssembler snapshots,
			PublishedArticleRepository publishedArticles, ArticleSearchSubmissionRecorder searchSubmissions,
			Clock clock) {
		this.authorizer = authorizer;
		this.persistence = persistence;
		this.reviewRecords = reviewRecords;
		this.tags = tags;
		this.snapshots = snapshots;
		this.publishedArticles = publishedArticles;
		this.searchSubmissions = searchSubmissions;
		this.clock = clock;
	}

	@Transactional
	public ArticleSnapshot decide(String siteCode, long actorId, long articleId, Long expectedVersion,
			ReviewDecision decision) {
		return switch (decision) {
			case ReviewDecision.Approve approve ->
					approve(siteCode, actorId, articleId, expectedVersion, approve.publishAt());
			case ReviewDecision.Reject reject ->
					reject(siteCode, actorId, articleId, expectedVersion, reject.reason().value());
		};
	}

	/**
	 * 认可：publishAt 为空即立即上线；非空则校验预约窗口后挂到这份 Revision 上，等到期由轮询发布。
	 * 两条路径都留下同一条认可的审核留痕，区别只是线上版本何时出现。
	 */
	@Transactional
	public ArticleSnapshot approve(String siteCode, long actorId, long articleId, Long expectedVersion,
			Instant publishAt) {
		long expected = persistence.requireExpectedVersion(expectedVersion);
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.ARTICLE_APPROVE);
		Instant now = Instant.now(clock);
		return applyDecision(site, articleId, expected,
				loaded -> loaded.approve(publishAt, expected, actorId, now));
	}

	@Transactional
	public ArticleSnapshot reject(String siteCode, long actorId, long articleId, Long expectedVersion,
			String reason) {
		long expected = persistence.requireExpectedVersion(expectedVersion);
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.ARTICLE_REJECT);
		ReviewReason validatedReason = new ReviewReason(reason);
		Instant now = Instant.now(clock);
		return applyDecision(site, articleId, expected,
				loaded -> loaded.reject(validatedReason, expected, actorId, now));
	}

	private ArticleSnapshot applyDecision(Site site, long articleId, long expected,
			Function<LoadedArticle, LoadedArticle.ReviewOutcome> decision) {
		LoadedArticle loaded = persistence.requireArticle(site, articleId);
		LoadedArticle.ReviewOutcome outcome = persistence.guardingConflict(articleId,
				() -> decision.apply(loaded));
		LoadedArticle saved = persistence.persistTransition(articleId, outcome.updated(), expected);
		if (outcome.publishedVersion() != null) {
			publishedArticles.publish(outcome.publishedVersion());
		}
		reviewRecords.append(outcome.record());
		if (outcome.publishedVersion() != null) {
			searchSubmissions.published(site, saved.article());
		}
		return snapshots.assemble(site, saved, tags.findArticleTags(site.id(), articleId));
	}
}
