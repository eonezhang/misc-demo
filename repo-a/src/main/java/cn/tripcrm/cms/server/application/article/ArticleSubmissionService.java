package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.article.Article;
import cn.tripcrm.cms.server.domain.article.ArticleNotFoundException;
import cn.tripcrm.cms.server.domain.article.ArticleRepository;
import cn.tripcrm.cms.server.domain.article.ArticleVersionConflictException;
import cn.tripcrm.cms.server.domain.article.InvalidArticleDataException;
import cn.tripcrm.cms.server.domain.article.LoadedArticle;
import cn.tripcrm.cms.server.domain.article.Revision;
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
 * 提审与撤回提交（工单 09）。提审把作者自己的 Revision 交进本站审核队列并冻结编辑；
 * 撤回只作用于待审内容，回到草稿后可以继续改并重新提审。
 *
 * <p>授权在这里：提交要求 article:submit、撤回要求 article:withdrawSubmission，且都必须是作者本人；
 * 不是本站成员统一 404。审核动作本身在 {@link ArticleReviewService}。
 */
@Service
public class ArticleSubmissionService {

	private final ArticleSiteAccess access;
	private final ArticleRepository articles;
	private final TagRepository tags;
	private final ArticleSnapshotAssembler snapshots;
	private final SubmissionReadinessValidator readiness;
	private final StaffAccountRepository accounts;
	private final Clock clock;

	public ArticleSubmissionService(ArticleSiteAccess access, ArticleRepository articles,
			TagRepository tags, ArticleSnapshotAssembler snapshots, SubmissionReadinessValidator readiness,
			StaffAccountRepository accounts, Clock clock) {
		this.access = access;
		this.articles = articles;
		this.tags = tags;
		this.snapshots = snapshots;
		this.readiness = readiness;
		this.accounts = accounts;
		this.clock = clock;
	}

	/** 提审：成功后 ReviewState 为待审，该 Revision 锁定不可再编辑。 */
	@Transactional
	public ArticleSnapshot submit(String siteCode, long actorId, long articleId, Long expectedVersion,
			String note) {
		long expected = requireExpectedVersion(expectedVersion);
		Site site = access.requirePermission(siteCode, actorId, Permission.ARTICLE_SUBMIT);
		LoadedArticle loaded = requireOwnedArticle(site, articleId, actorId);

		Instant now = Instant.now(clock);
		Revision submitted;
		try {
			// 先过状态与版本：对已在待审的内容重复提审应是 409，而不是被后续的硬校验说成 400。
			submitted = loaded.revision().submit(note, expected, actorId, now);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}
		List<SubmissionProblem> problems = readiness.problems(site, loaded);
		if (!problems.isEmpty()) {
			throw new ArticleSubmissionRejectedException(problems);
		}
		Article transitionedArticle;
		try {
			transitionedArticle = loaded.article().advanceVersion(expected, actorId, now);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}
		return save(site, articleId, transitionedArticle, submitted, expected);
	}

	/** 撤回提交：只作用于待审内容；回到草稿，提交说明随之作废。 */
	@Transactional
	public ArticleSnapshot withdrawSubmission(String siteCode, long actorId, long articleId,
			Long expectedVersion) {
		long expected = requireExpectedVersion(expectedVersion);
		Site site = access.requirePermission(siteCode, actorId, Permission.ARTICLE_WITHDRAW_SUBMISSION);
		LoadedArticle loaded = requireOwnedArticle(site, articleId, actorId);

		Instant now = Instant.now(clock);
		Article transitionedArticle;
		Revision transitionedRevision;
		try {
			transitionedArticle = loaded.article().advanceVersion(expected, actorId, now);
			transitionedRevision = loaded.revision().withdrawSubmission(expected, actorId, now);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}
		return save(site, articleId, transitionedArticle, transitionedRevision, expected);
	}

	private ArticleSnapshot save(Site site, long articleId, Article article, Revision revision,
			long expectedVersion) {
		LoadedArticle saved;
		try {
			saved = articles.transition(article, revision, expectedVersion);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}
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

	private LoadedArticle requireOwnedArticle(Site site, long articleId, long actorId) {
		LoadedArticle loaded = articles.findInSite(site.id(), articleId)
				.orElseThrow(() -> new ArticleNotFoundException(articleId));
		if (!loaded.article().ownedBy(actorId)) {
			throw new ArticleAccessDeniedException();
		}
		return loaded;
	}

}
