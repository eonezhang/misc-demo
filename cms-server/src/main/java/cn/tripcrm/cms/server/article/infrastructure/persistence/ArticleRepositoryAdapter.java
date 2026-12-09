package cn.tripcrm.cms.server.article.infrastructure.persistence;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.article.domain.repository.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.query.ReviewQueueCriteria;
import cn.tripcrm.cms.server.article.domain.query.ReviewQueuePage;
import cn.tripcrm.cms.server.article.domain.Revision;
import cn.tripcrm.cms.server.common.error.BusinessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Repository
public class ArticleRepositoryAdapter implements ArticleRepository {

	/** 与 V9__create_article.sql 的索引名一致；只有它才代表站点内 slug 重复。 */
	private static final String SLUG_UNIQUE_INDEX = "uq_article_slug_active";

	private final ArticleJpaRepository articles;
	private final ArticleRevisionJpaRepository revisions;
	private final ArticlePersistenceMapper mapper;
	private final NamedParameterJdbcTemplate jdbc;

	public ArticleRepositoryAdapter(ArticleJpaRepository articles, ArticleRevisionJpaRepository revisions,
			ArticlePersistenceMapper mapper, NamedParameterJdbcTemplate jdbc) {
		this.articles = articles;
		this.revisions = revisions;
		this.mapper = mapper;
		this.jdbc = jdbc;
	}

	@Override
	public Optional<LoadedArticle> findInSite(Long siteId, Long articleId) {
		return articles.findBySiteIdAndIdAndDeletedAtIsNull(siteId, articleId)
				.flatMap(article -> currentRevision(siteId, articleId)
						.map(revision -> new LoadedArticle(mapper.toDomain(article), mapper.toDomain(revision))));
	}

	@Override
	public List<Long> findExistingIds(Long siteId, List<Long> articleIds) {
		if (articleIds == null || articleIds.isEmpty()) {
			return List.of();
		}
		return articles.findBySiteIdAndIdInAndDeletedAtIsNull(siteId, articleIds).stream()
				.map(ArticleEntity::getId).toList();
	}

	/** 活动 Revision 优先；线上版本生效后没有活动 Revision 时回退到最近一份，避免已上线文章凭空 404。 */
	private Optional<ArticleRevisionEntity> currentRevision(Long siteId, Long articleId) {
		return revisions.findBySiteIdAndArticleIdAndActiveTrue(siteId, articleId)
				.or(() -> revisions.findFirstBySiteIdAndArticleIdOrderByIdDesc(siteId, articleId));
	}

	@Override
	public LoadedArticle insert(Article article, Revision revision) {
		return translatingSlugConflict(article.slug(), () -> {
			ArticleEntity stored = articles.saveAndFlush(mapper.toEntity(article));
			ArticleRevisionEntity storedRevision = revisions.saveAndFlush(
					mapper.toEntity(revision, stored.getId()));
			return new LoadedArticle(mapper.toDomain(stored), mapper.toDomain(storedRevision));
		});
	}

	@Override
	public LoadedArticle insertRevision(Article article, Revision revision, long expectedArticleVersion) {
		return translatingSlugConflict(article.slug(), () -> {
			int updated = articles.revise(article.siteId(), article.id(), article.slug(), article.columnId(),
					article.version(), article.updatedBy(), article.updatedAt(), expectedArticleVersion);
			if (updated == 0) {
				throw conflict(article.siteId(), article.id(), expectedArticleVersion);
			}
			revisions.deactivateActive(article.siteId(), article.id());
			ArticleRevisionEntity stored = revisions.saveAndFlush(
					mapper.toEntity(revision, article.id()));
			return new LoadedArticle(article, mapper.toDomain(stored));
		});
	}

	@Override
	public LoadedArticle revise(Article revised, Revision revision, long expectedVersion) {
		return translatingSlugConflict(revised.slug(), () -> {
			int updated = articles.revise(revised.siteId(), revised.id(), revised.slug(), revised.columnId(),
					revised.version(), revised.updatedBy(), revised.updatedAt(), expectedVersion);
			if (updated == 0) {
				throw conflict(revised.siteId(), revised.id(), expectedVersion);
			}
			revisions.saveAndFlush(mapper.toEntity(revision, revised.id()));
			return new LoadedArticle(revised, revision);
		});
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

	/** 纯计数器：原子自增并直接返回新值，一条 SQL，不回读、不参与乐观锁。 */
	@Override
	public long recordView(Long siteId, Long articleId) {
		try {
			return jdbc.queryForObject("""
					update article
					   set view_count = view_count + 1
					 where site_id = :siteId
					   and id = :id
					   and deleted_at is null
					returning view_count
					""", new MapSqlParameterSource().addValue("siteId", siteId).addValue("id", articleId),
					Long.class);
		} catch (EmptyResultDataAccessException noRow) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_NOT_FOUND);
		}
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
						queue.stream().map(ArticleRevisionEntity::getArticleId).toList())
				.stream()
				.collect(Collectors.toMap(ArticleEntity::getId, Function.identity()));
		List<LoadedArticle> loaded = queue.stream()
				.filter(revision -> articlesById.containsKey(revision.getArticleId()))
				.map(revision -> new LoadedArticle(mapper.toDomain(articlesById.get(revision.getArticleId())),
						mapper.toDomain(revision)))
				.toList();
		return new ReviewQueuePage(loaded, found.getTotalElements());
	}

	private static Sort sortOf(ReviewQueueCriteria criteria) {
		Sort.Direction direction = criteria.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC;
		return Sort.by(direction, criteria.sort().field()).and(Sort.by(direction, "id"));
	}

	private BusinessException conflict(Long siteId, Long articleId, long expectedVersion) {
		return articles.findBySiteIdAndIdAndDeletedAtIsNull(siteId, articleId)
				.map(current -> new BusinessException(ArticleErrorCode.ARTICLE_VERSION_CONFLICT,
						articleId, current.getVersion(), current.getUpdatedBy()))
				.orElseGet(() -> new BusinessException(ArticleErrorCode.ARTICLE_VERSION_CONFLICT,
						articleId, 0L, null));
	}

	private static LoadedArticle translatingSlugConflict(String slug, Supplier<LoadedArticle> action) {
		try {
			return action.get();
		} catch (DataIntegrityViolationException violation) {
			if (isSlugConflict(violation)) {
				throw new BusinessException(ArticleErrorCode.ARTICLE_SLUG_CONFLICT, slug);
			}
			throw violation;
		}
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
