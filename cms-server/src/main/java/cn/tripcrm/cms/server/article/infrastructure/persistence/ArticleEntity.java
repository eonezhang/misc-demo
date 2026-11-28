package cn.tripcrm.cms.server.article.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** article 表的形状（V9__create_article.sql 是唯一权威）。 */
@Entity
@Table(name = "article")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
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
}
