package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.article.Article;
import cn.tripcrm.cms.server.domain.article.ArticleNotFoundException;
import cn.tripcrm.cms.server.domain.article.ArticleRepository;
import cn.tripcrm.cms.server.domain.article.ArticleVersionConflictException;
import cn.tripcrm.cms.server.domain.article.InvalidArticleDataException;
import cn.tripcrm.cms.server.domain.article.LoadedArticle;
import cn.tripcrm.cms.server.domain.article.PublishedArticleRepository;
import cn.tripcrm.cms.server.domain.article.PublishedVersion;
import cn.tripcrm.cms.server.domain.article.ReviewConclusion;
import cn.tripcrm.cms.server.domain.article.ReviewReason;
import cn.tripcrm.cms.server.domain.article.ReviewRecord;
import cn.tripcrm.cms.server.domain.article.ReviewRecordRepository;
import cn.tripcrm.cms.server.domain.article.Revision;
import cn.tripcrm.cms.server.domain.article.ScheduledPublication;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import cn.tripcrm.cms.server.domain.tag.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * 认可与打回（工单 09）。审核动作只推进审核阶段并追加留痕；真正的上线由工单 10 接上（ADR-0002）。
 *
 * <p>两道独立的闸门：角色必须持有 article:approve / article:reject；即便映射被编辑成持有，
 * 文章聚合仍会拒绝"提交者本人审自己那份内容"（自审自批禁令）。
 * 两人同时审同一份内容时，后者的 expectedVersion 已过期，返回 409 并带上对方推进到的版本。
 */
@Service
public class ArticleReviewService {

	private final ArticleSiteAccess access;
	private final ArticleRepository articles;
	private final ReviewRecordRepository reviewRecords;
	private final TagRepository tags;
	private final ArticleSnapshotAssembler snapshots;
	private final PublishedArticleRepository publishedArticles;
	private final StaffAccountRepository accounts;
	private final Clock clock;

	public ArticleReviewService(ArticleSiteAccess access, ArticleRepository articles,
			ReviewRecordRepository reviewRecords, TagRepository tags, ArticleSnapshotAssembler snapshots,
			PublishedArticleRepository publishedArticles, StaffAccountRepository accounts, Clock clock) {
		this.access = access;
		this.articles = articles;
		this.reviewRecords = reviewRecords;
		this.tags = tags;
		this.snapshots = snapshots;
		this.publishedArticles = publishedArticles;
		this.accounts = accounts;
		this.clock = clock;
	}

	/**
	 * 认可：publishAt 为空即立即上线；非空则校验预约窗口后挂到这份 Revision 上，等到期由轮询发布。
	 * 两条路径都留下同一条认可的审核留痕，区别只是线上版本何时出现。
	 */
	@Transactional
	public ArticleSnapshot approve(String siteCode, long actorId, long articleId, Long expectedVersion,
			Instant publishAt) {
		return review(siteCode, actorId, articleId, expectedVersion, Permission.ARTICLE_APPROVE,
				ReviewConclusion.APPROVE, null, publishAt);
	}

	@Transactional
	public ArticleSnapshot reject(String siteCode, long actorId, long articleId, Long expectedVersion,
			String reason) {
		return review(siteCode, actorId, articleId, expectedVersion, Permission.ARTICLE_REJECT,
				ReviewConclusion.REJECT, reason, null);
	}

	private ArticleSnapshot review(String siteCode, long actorId, long articleId, Long expectedVersion,
			Permission permission, ReviewConclusion conclusion, String rawReason, Instant requestedPublishAt) {
		long expected = requireExpectedVersion(expectedVersion);
		Site site = access.requireReviewPermission(siteCode, actorId, permission);
		ReviewReason reason = conclusion == ReviewConclusion.REJECT ? new ReviewReason(rawReason) : null;
		LoadedArticle loaded = articles.findInSite(site.id(), articleId)
				.orElseThrow(() -> new ArticleNotFoundException(articleId));
		loaded.article().requireIndependentReviewer(loaded.revision(), actorId);

		Instant now = Instant.now(clock);
		boolean approving = conclusion == ReviewConclusion.APPROVE;
		// 预约时间先过窗口校验：越界时整次认可失败，不写任何状态与留痕。
		ScheduledPublication schedule = approving && requestedPublishAt != null
				? ScheduledPublication.withinWindow(requestedPublishAt, now)
				: null;
		Article transitionedArticle;
		Revision decided;
		try {
			// 认可即上线（ADR-0002）：无预约时线上事实在同一事务里推进；带预约时只推进审核阶段与版本，
			// 线上事实留到轮询到期再改变；打回只动审核阶段。
			transitionedArticle = approving && schedule == null
					? loaded.article().publish(expected, actorId, now)
					: loaded.article().advanceVersion(expected, actorId, now);
			decided = approving
					? loaded.revision().approve(schedule == null ? null : schedule.publishAt(), expected,
							actorId, now)
					: loaded.revision().reject(reason, expected, actorId, now);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}

		LoadedArticle saved;
		try {
			saved = articles.transition(transitionedArticle, decided, expected);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}
		if (approving && schedule == null) {
			// 逐字冻结被认可的那份内容：Markdown 与 HTML 一起进线上版本（ADR-0003）。
			publishedArticles.publish(PublishedVersion.freeze(site.id(), articleId, loaded.revision().id(),
					loaded.revision().content(), now));
		}
		reviewRecords.append(new ReviewRecord(null, site.id(), articleId, loaded.revision().id(), actorId,
				conclusion, reason == null ? null : reason.value(), loaded.revision().submissionNote(),
				now));
		return snapshots.assemble(site, saved, tags.findArticleTags(site.id(), articleId), List.of());
	}

	private long requireExpectedVersion(Long expectedVersion) {
		if (expectedVersion == null) {
			throw new InvalidArticleDataException("expectedVersion", "EXPECTED_VERSION_REQUIRED");
		}
		return expectedVersion;
	}

	private ArticleConflictException conflict(long articleId, ArticleVersionConflictException conflict) {
		String lastModifiedBy = conflict.lastModifiedBy() == null ? null
				: accounts.findById(conflict.lastModifiedBy()).map(StaffAccount::username).orElse(null);
		return new ArticleConflictException(articleId, conflict.currentVersion(), lastModifiedBy);
	}

}
