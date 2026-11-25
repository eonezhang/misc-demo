package cn.tripcrm.cms.server.article.infrastructure.persistence;

import cn.tripcrm.cms.server.article.domain.ArticleDomainException;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.Revision;
import cn.tripcrm.cms.server.article.domain.ReviewQueueCriteria;
import cn.tripcrm.cms.server.article.domain.ReviewQueuePage;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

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
				.flatMap(article -> currentRevision(siteId, articleId)
						.map(revision -> new LoadedArticle(article.toDomain(), revision.toDomain(codec))));
	}

	/** 活动 Revision 优先；线上版本生效后没有活动 Revision 时回退到最近一份，避免已上线文章凭空 404。 */
	private Optional<ArticleRevisionEntity> currentRevision(Long siteId, Long articleId) {
		return revisions.findBySiteIdAndArticleIdAndActiveTrue(siteId, articleId)
				.or(() -> revisions.findFirstBySiteIdAndArticleIdOrderByIdDesc(siteId, articleId));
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
				throw new ArticleDomainException.SlugConflict(article.slug());
			}
			throw violation;
		}
	}

	@Override
	public LoadedArticle insertRevision(Article article, Revision revision, long expectedArticleVersion) {
		try {
			int updated = articles.revise(article.siteId(), article.id(), article.slug(), article.columnId(),
					article.version(), article.updatedBy(), article.updatedAt(), expectedArticleVersion);
			if (updated == 0) {
				throw conflict(article.siteId(), article.id(), expectedArticleVersion);
			}
			revisions.deactivateActive(article.siteId(), article.id());
			ArticleRevisionEntity stored = revisions.saveAndFlush(ArticleRevisionEntity.from(revision, article.id(), codec));
			return new LoadedArticle(article, stored.toDomain(codec));
		} catch (DataIntegrityViolationException violation) {
			if (isSlugConflict(violation)) {
				throw new ArticleDomainException.SlugConflict(article.slug());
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
				throw new ArticleDomainException.SlugConflict(revised.slug());
			}
			throw violation;
		}
	}

	@Override
	public LoadedArticle transition(Article article, Revision revision, long expectedVersion) {
		int updated = articles.transition(article.siteId(), article.id(),
				article.publicationState().name(), article.publishedAt(), article.version(),
				article.updatedBy(), article.updatedAt(), expectedVersion);
		if (updated == 0) {
			throw conflict(article.siteId(), article.id(), expectedVersion);
		}
		int transitioned = revisions.transition(article.siteId(), article.id(), revision.id(),
				revision.reviewState().name(), revision.submittedAt(), revision.active(), revision.submittedBy(),
				revision.submissionNote(), revision.publishAt(), revision.version(), revision.updatedBy(),
				revision.updatedAt(), expectedVersion);
		if (transitioned == 0) {
			throw conflict(article.siteId(), article.id(), expectedVersion);
		}
		return new LoadedArticle(article, revision);
	}

	@Override
	public void softDelete(Article deleted, long expectedVersion) {
		int updated = articles.softDelete(deleted.siteId(), deleted.id(), deleted.deletedAt(),
				deleted.version(), deleted.updatedBy(), deleted.updatedAt(), expectedVersion);
		if (updated == 0) {
			throw conflict(deleted.siteId(), deleted.id(), expectedVersion);
		}
	}

	@Override
	public long recordView(Long siteId, Long articleId) {
		if (articles.incrementViewCount(siteId, articleId) == 0) {
			throw new ArticleDomainException.NotFound(articleId);
		}
		return articles.findBySiteIdAndIdAndDeletedAtIsNull(siteId, articleId)
				.map(ArticleEntity::viewCount)
				.orElse(0L);
	}

	@Override
	public ReviewQueuePage findReviewQueue(Long siteId, ReviewQueueCriteria criteria, int page, int size) {
		Page<ArticleRevisionEntity> found = revisions.findQueuePage(siteId, criteria.state().name(),
				PageRequest.of(page, size, sortOf(criteria)));
		List<ArticleRevisionEntity> queue = found.getContent();
		if (queue.isEmpty()) {
			return new ReviewQueuePage(List.of(), found.getTotalElements());
		}
		Map<Long, ArticleEntity> articlesById = articles
				.findBySiteIdAndIdInAndDeletedAtIsNull(siteId,
						queue.stream().map(ArticleRevisionEntity::articleId).toList())
				.stream()
				.collect(Collectors.toMap(ArticleEntity::id, Function.identity()));
		List<LoadedArticle> loaded = queue.stream()
				.filter(revision -> articlesById.containsKey(revision.articleId()))
				.map(revision -> new LoadedArticle(articlesById.get(revision.articleId()).toDomain(),
						revision.toDomain(codec)))
				.toList();
		return new ReviewQueuePage(loaded, found.getTotalElements());
	}

	private static Sort sortOf(ReviewQueueCriteria criteria) {
		Sort.Direction direction = criteria.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC;
		return Sort.by(direction, criteria.sort().field()).and(Sort.by(direction, "id"));
	}

	private ArticleDomainException.VersionConflict conflict(Long siteId, Long articleId, long expectedVersion) {
		return articles.findBySiteIdAndIdAndDeletedAtIsNull(siteId, articleId)
				.map(current -> new ArticleDomainException.VersionConflict(expectedVersion, current.version(),
						current.updatedBy()))
				.orElseGet(() -> new ArticleDomainException.VersionConflict(expectedVersion, 0, null));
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
