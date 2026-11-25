package cn.tripcrm.cms.server.article.application;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.ArticleDomainException;
import cn.tripcrm.cms.server.article.domain.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.common.security.SiteAccessDeniedException;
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
			throw new ArticleDomainException.InvalidData("expectedVersion", "EXPECTED_VERSION_REQUIRED");
		}
		return expectedVersion;
	}

	LoadedArticle requireArticle(Site site, long articleId) {
		return articles.findInSite(site.id(), articleId)
				.orElseThrow(() -> new ArticleDomainException.NotFound(articleId));
	}

	LoadedArticle requireOwnedArticle(Site site, long articleId, long actorId) {
		LoadedArticle loaded = requireArticle(site, articleId);
		if (!loaded.ownedBy(actorId)) {
			throw new SiteAccessDeniedException();
		}
		return loaded;
	}

	<T> T guardingConflict(long articleId, Supplier<T> action) {
		try {
			return action.get();
		} catch (ArticleDomainException.VersionConflict conflict) {
			throw translate(articleId, conflict);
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

	private ArticleConflictException translate(long articleId, ArticleDomainException.VersionConflict conflict) {
		return new ArticleConflictException(articleId, conflict.currentVersion(),
				usernames.resolve(conflict.lastModifiedBy()));
	}
}
