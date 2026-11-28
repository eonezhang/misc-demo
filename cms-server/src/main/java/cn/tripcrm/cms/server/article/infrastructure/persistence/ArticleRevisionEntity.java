package cn.tripcrm.cms.server.article.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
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
import java.util.List;

/** article_revision 表的形状（V9__create_article.sql 是唯一权威）。 */
@Entity
@Table(name = "article_revision")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ArticleRevisionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(name = "article_id", nullable = false)
	private Long articleId;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(nullable = false, columnDefinition = "text")
	private String summary;

	@Column(name = "body_markdown", nullable = false, columnDefinition = "text")
	private String bodyMarkdown;

	@Column(name = "body_html", nullable = false, columnDefinition = "text")
	private String bodyHtml;

	@Column(name = "cover_media_id")
	private Long coverMediaId;

	@Column(name = "access_policy", nullable = false, length = 16)
	private String accessPolicy;

	@Column(name = "seo_title", length = 70)
	private String seoTitle;

	@Column(name = "seo_description", length = 170)
	private String seoDescription;

	@Convert(converter = SeoKeywordsConverter.class)
	@Column(name = "seo_keywords", columnDefinition = "text")
	private List<String> seoKeywords;

	@Column(name = "seo_share_image_id")
	private Long seoShareImageId;

	@Column(name = "review_state", nullable = false, length = 16)
	private String reviewState;

	@Column(name = "submitted_at")
	private Instant submittedAt;

	@Column(name = "submitted_by")
	private Long submittedBy;

	@Column(name = "submission_note", columnDefinition = "text")
	private String submissionNote;

	@Column(name = "publish_at")
	private Instant publishAt;

	@Column(nullable = false)
	private long version;

	@Column(nullable = false)
	private boolean active;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "updated_by", nullable = false)
	private long updatedBy;
}
