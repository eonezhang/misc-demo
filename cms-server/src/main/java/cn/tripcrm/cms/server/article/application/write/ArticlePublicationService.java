package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.article.application.dto.ArticleSnapshot;
import cn.tripcrm.cms.server.article.application.assembler.ArticleSnapshotAssembler;
import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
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

/**
 * 线上事实的终局与预约反悔动作（工单 10 / 16）：撤回、作废预约与软删。
 *
 * <p>撤回必须写理由，且落在只增不改的审核留痕里；撤回后这份内容回到草稿，
 * 重新上线必须再次走提审与认可，"曾经通过"不构成永久通行证。
 * 仍在线或已通过的内容禁止直接删除——删除必须先撤回，软删是终态。
 */
@Service
public class ArticlePublicationService {

	private final SiteContextAuthorizer authorizer;
	private final ArticleTransitionPersistence persistence;
	private final ReviewRecordRepository reviewRecords;
	private final TagRepository tags;
	private final ArticleSnapshotAssembler snapshots;
	private final ArticleSearchSubmissionRecorder searchSubmissions;
	private final Clock clock;

	public ArticlePublicationService(SiteContextAuthorizer authorizer, ArticleTransitionPersistence persistence,
			ReviewRecordRepository reviewRecords, TagRepository tags, ArticleSnapshotAssembler snapshots,
			ArticleSearchSubmissionRecorder searchSubmissions, Clock clock) {
		this.authorizer = authorizer;
		this.persistence = persistence;
		this.reviewRecords = reviewRecords;
		this.tags = tags;
		this.snapshots = snapshots;
		this.searchSubmissions = searchSubmissions;
		this.clock = clock;
	}

	/** 撤回：线上内容立即消失，前台该 slug 从此 404；理由与执行人写进审核留痕。 */
	@Transactional
	public ArticleSnapshot withdraw(String siteCode, long actorId, long articleId, Long expectedVersion,
			String rawReason) {
		long expected = persistence.requireExpectedVersion(expectedVersion);
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.ARTICLE_WITHDRAW);
		ReviewReason reason = new ReviewReason(rawReason);
		LoadedArticle loaded = persistence.requireArticle(site, articleId);

		Instant now = Instant.now(clock);
		LoadedArticle.TransitionWithRecord outcome = persistence.guardingConflict(articleId,
				() -> loaded.withdraw(reason, expected, actorId, now));
		LoadedArticle saved = persistence.persistTransition(articleId, outcome.updated(), expected);
		reviewRecords.append(outcome.record());
		searchSubmissions.removed(site, saved.article(), now);
		return snapshots.assemble(site, saved, tags.findArticleTags(site.id(), articleId));
	}

	/** 作废待生效预约：清空预约时间并退回草稿，记录 SCHEDULE_VOIDED 留痕。 */
	@Transactional
	public ArticleSnapshot voidSchedule(String siteCode, long actorId, long articleId, Long expectedVersion) {
		long expected = persistence.requireExpectedVersion(expectedVersion);
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.ARTICLE_CANCEL_SCHEDULED_PUBLICATION);
		LoadedArticle loaded = persistence.requireArticle(site, articleId);

		Instant now = Instant.now(clock);
		LoadedArticle.TransitionWithRecord outcome = persistence.guardingConflict(articleId,
				() -> loaded.cancelSchedule(expected, actorId, now));
		LoadedArticle saved = persistence.persistTransition(articleId, outcome.updated(), expected);
		reviewRecords.append(outcome.record());
		return snapshots.assemble(site, saved, tags.findArticleTags(site.id(), articleId));
	}

	/**
	 * 软删：仅当文章既未上线、这份内容也未被通过。删除后不出现在任何列表与前台，slug 立即释放。
	 * 版本取刚读到的值，并发的编辑仍会在条件更新里落败成 409。
	 */
	@Transactional
	public void delete(String siteCode, long actorId, long articleId) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.ARTICLE_DELETE);
		LoadedArticle loaded = persistence.requireArticle(site, articleId);
		Article deleted = loaded.softDelete(actorId, Instant.now(clock));
		persistence.persistSoftDelete(articleId, deleted, loaded.article().version());
	}
}
