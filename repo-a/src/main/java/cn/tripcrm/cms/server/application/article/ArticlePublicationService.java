package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.article.Article;
import cn.tripcrm.cms.server.domain.article.ArticleNotFoundException;
import cn.tripcrm.cms.server.domain.article.ArticleRepository;
import cn.tripcrm.cms.server.domain.article.ArticleVersionConflictException;
import cn.tripcrm.cms.server.domain.article.InvalidArticleDataException;
import cn.tripcrm.cms.server.domain.article.LoadedArticle;
import cn.tripcrm.cms.server.domain.article.ReviewConclusion;
import cn.tripcrm.cms.server.domain.article.ReviewReason;
import cn.tripcrm.cms.server.domain.article.ReviewRecord;
import cn.tripcrm.cms.server.domain.article.ReviewRecordRepository;
import cn.tripcrm.cms.server.domain.article.ReviewState;
import cn.tripcrm.cms.server.domain.article.Revision;
import cn.tripcrm.cms.server.domain.article.ScheduledPublicationNotPendingException;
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
 * 线上事实的两个终局动作（工单 10）：撤回与软删。
 *
 * <p>撤回必须写理由，且落在只增不改的审核留痕里；撤回后这份内容回到草稿，
 * 重新上线必须再次走提审与认可，"曾经通过"不构成永久通行证。
 * 仍在线或已通过的内容禁止直接删除——删除必须先撤回，软删是终态。
 */
@Service
public class ArticlePublicationService {

	private final ArticleSiteAccess access;
	private final ArticleRepository articles;
	private final ReviewRecordRepository reviewRecords;
	private final TagRepository tags;
	private final ArticleSnapshotAssembler snapshots;
	private final StaffAccountRepository accounts;
	private final Clock clock;

	public ArticlePublicationService(ArticleSiteAccess access, ArticleRepository articles,
			ReviewRecordRepository reviewRecords, TagRepository tags, ArticleSnapshotAssembler snapshots,
			StaffAccountRepository accounts, Clock clock) {
		this.access = access;
		this.articles = articles;
		this.reviewRecords = reviewRecords;
		this.tags = tags;
		this.snapshots = snapshots;
		this.accounts = accounts;
		this.clock = clock;
	}

	/** 撤回：线上内容立即消失，前台该 slug 从此 404；理由与执行人写进审核留痕。 */
	@Transactional
	public ArticleSnapshot withdraw(String siteCode, long actorId, long articleId, Long expectedVersion,
			String rawReason) {
		long expected = requireExpectedVersion(expectedVersion);
		Site site = access.requirePermission(siteCode, actorId, Permission.ARTICLE_WITHDRAW);
		ReviewReason reason = new ReviewReason(rawReason);
		LoadedArticle loaded = requireArticle(site, articleId);

		Instant now = Instant.now(clock);
		Article withdrawn;
		Revision reopened;
		try {
			withdrawn = loaded.article().withdraw(expected, actorId, now);
			reopened = loaded.revision().reopenAfterWithdrawal(expected, actorId, now);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}

		LoadedArticle saved;
		try {
			saved = articles.transition(withdrawn, reopened, expected);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}
		reviewRecords.append(new ReviewRecord(null, site.id(), articleId, loaded.revision().id(), actorId,
				ReviewConclusion.WITHDRAW, reason.value(), loaded.revision().submissionNote(), now));
		return snapshots.assemble(site, saved, tags.findArticleTags(site.id(), articleId), List.of());
	}

	/**
	 * 作废预约：只清空预约时间，审核阶段仍是已通过，因此它不会被撤回、也不会错误地报告"内容已下线"。
	 * 用于尚未上线的已通过内容反悔一次预约；到期时自动作废走同一个领域迁移。
	 */
	@Transactional
	public ArticleSnapshot voidSchedule(String siteCode, long actorId, long articleId, Long expectedVersion) {
		long expected = requireExpectedVersion(expectedVersion);
		Site site = access.requireReviewPermission(siteCode, actorId, Permission.ARTICLE_APPROVE);
		LoadedArticle loaded = requireArticle(site, articleId);
		if (loaded.revision().reviewState() != ReviewState.APPROVED) {
			throw new ScheduledPublicationNotPendingException(loaded.revision().reviewState(),
					loaded.revision().publishAt() != null);
		}

		Instant now = Instant.now(clock);
		Article advanced;
		Revision voided;
		try {
			advanced = loaded.article().advanceVersion(expected, actorId, now);
			voided = loaded.revision().voidSchedule(expected, actorId, now);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}

		LoadedArticle saved;
		try {
			saved = articles.transition(advanced, voided, expected);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}
		reviewRecords.append(new ReviewRecord(null, site.id(), articleId, loaded.revision().id(), actorId,
				ReviewConclusion.SCHEDULE_VOIDED, null, loaded.revision().submissionNote(), now));
		return snapshots.assemble(site, saved, tags.findArticleTags(site.id(), articleId), List.of());
	}

	/**
	 * 软删：仅当文章既未上线、这份内容也未被通过。删除后不出现在任何列表与前台，slug 立即释放。
	 * 版本取刚读到的值，并发的编辑仍会在条件更新里落败成 409。
	 */
	@Transactional
	public void delete(String siteCode, long actorId, long articleId) {
		Site site = access.requirePermission(siteCode, actorId, Permission.ARTICLE_DELETE);
		LoadedArticle loaded = requireArticle(site, articleId);
		loaded.article().requireSoftDeletable(loaded.revision());
		Article deleted = loaded.article().softDelete(loaded.article().version(), actorId,
				Instant.now(clock));
		try {
			articles.softDelete(deleted, loaded.article().version());
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}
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

	private LoadedArticle requireArticle(Site site, long articleId) {
		return articles.findInSite(site.id(), articleId)
				.orElseThrow(() -> new ArticleNotFoundException(articleId));
	}
}
