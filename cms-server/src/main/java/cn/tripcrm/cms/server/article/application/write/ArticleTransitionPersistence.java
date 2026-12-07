package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.article.domain.repository.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.application.StaffUsernameResolver;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * 文章写路径的内部加载、乐观锁持久化与冲突用户名富化：
 * 收拢分散在草稿、提审、审核、发布各用例中的重复 expectedVersion 校验与 VersionConflict 翻译。
 */
@Component
class ArticleTransitionPersistence {

	private final ArticleRepository articles;
	private final StaffUsernameResolver usernames;

	ArticleTransitionPersistence(ArticleRepository articles, StaffUsernameResolver usernames) {
		this.articles = articles;
		this.usernames = usernames;
	}

	long requireExpectedVersion(Long expectedVersion) {
		if (expectedVersion == null) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"expectedVersion", "EXPECTED_VERSION_REQUIRED");
		}
		return expectedVersion;
	}

	LoadedArticle requireArticle(Site site, long articleId) {
		return articles.findInSite(site.id(), articleId)
				.orElseThrow(() -> new BusinessException(ArticleErrorCode.ARTICLE_NOT_FOUND));
	}

	LoadedArticle requireOwnedArticle(Site site, long articleId, long actorId) {
		LoadedArticle loaded = requireArticle(site, articleId);
		if (!loaded.ownedBy(actorId)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		return loaded;
	}

	<T> T guardingConflict(long articleId, Supplier<T> action) {
		try {
			return action.get();
		} catch (BusinessException ex) {
			if (!ex.is(ArticleErrorCode.ARTICLE_VERSION_CONFLICT)) {
				throw ex;
			}
			throw translateConflict(articleId, ex);
		}
	}

	LoadedArticle persistEdit(long articleId, LoadedArticle.EditOutcome outcome, long expectedVersion) {
		LoadedArticle updated = outcome.updated();
		return guardingConflict(articleId, () -> outcome.insertedNewRevision()
				? articles.insertRevision(updated.article(), updated.revision(), expectedVersion)
				: articles.revise(updated.article(), updated.revision(), expectedVersion));
	}

	LoadedArticle persistTransition(long articleId, LoadedArticle updated, long expectedVersion) {
		return guardingConflict(articleId,
				() -> articles.transition(updated.article(), updated.revision(), expectedVersion));
	}

	void persistSoftDelete(long articleId, Article deleted, long expectedVersion) {
		guardingConflict(articleId, () -> {
			articles.softDelete(deleted, expectedVersion);
			return null;
		});
	}

	private BusinessException translateConflict(long articleId, BusinessException ex) {
		Long modifierId = ex.arg("lastModifiedBy") instanceof Long id ? id : null;
		BusinessException translated = ex.withArg("lastModifiedBy", usernames.resolve(modifierId));
		return translated.arg("articleId") == null ? translated.withArg("articleId", articleId) : translated;
	}
}
