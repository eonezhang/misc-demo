package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.article.application.dto.ArticleSnapshot;
import cn.tripcrm.cms.server.article.application.assembler.ArticleSnapshotAssembler;
import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.value.SubmissionProblem;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.tag.domain.TagRepository;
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

	private final SiteContextAuthorizer authorizer;
	private final ArticleTransitionPersistence persistence;
	private final TagRepository tags;
	private final ArticleSnapshotAssembler snapshots;
	private final SubmissionReadinessValidator readiness;
	private final Clock clock;

	public ArticleSubmissionService(SiteContextAuthorizer authorizer, ArticleTransitionPersistence persistence,
			TagRepository tags, ArticleSnapshotAssembler snapshots, SubmissionReadinessValidator readiness,
			Clock clock) {
		this.authorizer = authorizer;
		this.persistence = persistence;
		this.tags = tags;
		this.snapshots = snapshots;
		this.readiness = readiness;
		this.clock = clock;
	}

	/** 提审：成功后 ReviewState 为待审，该 Revision 锁定不可再编辑。 */
	@Transactional
	public ArticleSnapshot submit(String siteCode, long actorId, long articleId, Long expectedVersion,
			String note) {
		long expected = persistence.requireExpectedVersion(expectedVersion);
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.ARTICLE_SUBMIT);
		LoadedArticle loaded = persistence.requireOwnedArticle(site, articleId, actorId);

		Instant now = Instant.now(clock);
		// 先过状态与版本：对已在待审的内容重复提审应是 409，而不是被后续的硬校验说成 400。
		LoadedArticle transitioned = persistence.guardingConflict(articleId,
				() -> loaded.submit(note, expected, actorId, now));
		List<SubmissionProblem> problems = readiness.problems(site, loaded);
		if (!problems.isEmpty()) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_SUBMISSION_REJECTED)
					.withProperty("problems", problems);
		}
		LoadedArticle saved = persistence.persistTransition(articleId, transitioned, expected);
		return snapshots.assemble(site, saved, tags.findArticleTags(site.id(), articleId));
	}

	/** 撤回提交：只作用于待审内容；回到草稿，提交说明随之作废。 */
	@Transactional
	public ArticleSnapshot withdrawSubmission(String siteCode, long actorId, long articleId,
			Long expectedVersion) {
		long expected = persistence.requireExpectedVersion(expectedVersion);
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.ARTICLE_WITHDRAW_SUBMISSION);
		LoadedArticle loaded = persistence.requireOwnedArticle(site, articleId, actorId);

		Instant now = Instant.now(clock);
		LoadedArticle transitioned = persistence.guardingConflict(articleId,
				() -> loaded.withdrawSubmission(expected, actorId, now));
		LoadedArticle saved = persistence.persistTransition(articleId, transitioned, expected);
		return snapshots.assemble(site, saved, tags.findArticleTags(site.id(), articleId));
	}
}
