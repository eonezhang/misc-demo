package cn.tripcrm.cms.server.infrastructure.persistence.article;

import cn.tripcrm.cms.server.domain.article.Article;
import cn.tripcrm.cms.server.domain.article.PublicationState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** article 表的形状（V9__create_article.sql 是唯一权威）。 */
@Entity
@Table(name = "article")
public class ArticleEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(length = 80)
	private String slug;

	@Column(name = "column_id")
	private Long columnId;

	@Column(name = "publication_state", nullable = false, length = 24)
	private String publicationState;

	@Column(name = "published_at")
	private Instant publishedAt;

	@Column(name = "view_count", nullable = false)
	private long viewCount;

	@Column(name = "author_id", nullable = false)
	private long authorId;

	@Column(nullable = false)
	private long version;

	@Column(name = "created_by", nullable = false)
	private long createdBy;

	@Column(name = "updated_by", nullable = false)
	private long updatedBy;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "deleted_at")
	private Instant deletedAt;

	protected ArticleEntity() {
	}

	static ArticleEntity from(Article article) {
		ArticleEntity entity = new ArticleEntity();
		entity.id = article.id();
		entity.siteId = article.siteId();
		entity.slug = article.slug();
		entity.columnId = article.columnId();
		entity.publicationState = article.publicationState().name();
		entity.publishedAt = article.publishedAt();
		entity.viewCount = article.viewCount();
		entity.authorId = article.authorId();
		entity.version = article.version();
		entity.createdBy = article.createdBy();
		entity.updatedBy = article.updatedBy();
		entity.createdAt = article.createdAt();
		entity.updatedAt = article.updatedAt();
		entity.deletedAt = article.deletedAt();
		return entity;
	}

	Article toDomain() {
		return Article.stored(id, siteId, slug, columnId, PublicationState.valueOf(publicationState),
				publishedAt, viewCount, authorId, version, createdBy, updatedBy, createdAt, updatedAt, deletedAt);
	}

	Long id() {
		return id;
	}

	long version() {
		return version;
	}

	long updatedBy() {
		return updatedBy;
	}

	long viewCount() {
		return viewCount;
	}
}
