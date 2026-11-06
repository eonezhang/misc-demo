package cn.tripcrm.cms.server.infrastructure.persistence;

import cn.tripcrm.cms.server.domain.article.Article;
import cn.tripcrm.cms.server.domain.article.ArticleRepository;
import cn.tripcrm.cms.server.domain.article.ArticleSlugConflictException;
import cn.tripcrm.cms.server.domain.article.ArticleVersionConflictException;
import cn.tripcrm.cms.server.domain.article.LoadedArticle;
import cn.tripcrm.cms.server.domain.article.Revision;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class ArticleRepositoryAdapter implements ArticleRepository {

	/** 与 V9__create_article.sql 的索引名一致；只有它才代表站点内 slug 重复。 */
	private static final String SLUG_UNIQUE_INDEX = "uq_article_slug_active";

	private final ArticleJpaRepository articles;
	private final ArticleRevisionJpaRepository revisions;
	private final SeoKeywordsCodec codec;

	public ArticleRepositoryAdapter(ArticleJpaRepository articles, ArticleRevisionJpaRepository revisions,
			SeoKeywordsCodec codec) {
		this.articles = articles;
		this.revisions = revisions;
		this.codec = codec;
	}

	@Override
	public Optional<LoadedArticle> findInSite(Long siteId, Long articleId) {
		return articles.findBySiteIdAndIdAndDeletedAtIsNull(siteId, articleId)
				.flatMap(article -> revisions.findBySiteIdAndArticleId(siteId, articleId)
						.map(revision -> new LoadedArticle(article.toDomain(), revision.toDomain(codec))));
	}

	@Override
	public LoadedArticle insert(Article article, Revision revision) {
		try {
			ArticleEntity stored = articles.saveAndFlush(ArticleEntity.from(article));
			ArticleRevisionEntity storedRevision = revisions.saveAndFlush(
					ArticleRevisionEntity.from(revision, stored.id(), codec));
			return new LoadedArticle(stored.toDomain(), storedRevision.toDomain(codec));
		} catch (DataIntegrityViolationException violation) {
			if (isSlugConflict(violation)) {
				throw new ArticleSlugConflictException(article.slug());
			}
			throw violation;
		}
	}

	@Override
	public LoadedArticle revise(Article revised, Revision revision, long expectedVersion) {
		try {
			int updated = articles.revise(revised.siteId(), revised.id(), revised.slug(), revised.columnId(),
					revised.version(), revised.updatedBy(), revised.updatedAt(), expectedVersion);
			if (updated == 0) {
				throw conflict(revised.siteId(), revised.id(), expectedVersion);
			}
			revisions.saveAndFlush(ArticleRevisionEntity.from(revision, revised.id(), codec));
			return new LoadedArticle(revised, revision);
		} catch (DataIntegrityViolationException violation) {
			if (isSlugConflict(violation)) {
				throw new ArticleSlugConflictException(revised.slug());
			}
			throw violation;
		}
	}

	private ArticleVersionConflictException conflict(Long siteId, Long articleId, long expectedVersion) {
		return articles.findBySiteIdAndIdAndDeletedAtIsNull(siteId, articleId)
				.map(current -> new ArticleVersionConflictException(expectedVersion, current.version(),
						current.updatedBy()))
				.orElseGet(() -> new ArticleVersionConflictException(expectedVersion, 0, null));
	}

	private static boolean isSlugConflict(DataIntegrityViolationException violation) {
		for (Throwable cause = violation; cause != null; cause = cause.getCause()) {
			String message = cause.getMessage();
			if (message != null && message.contains(SLUG_UNIQUE_INDEX)) {
				return true;
			}
		}
		return false;
	}
}
