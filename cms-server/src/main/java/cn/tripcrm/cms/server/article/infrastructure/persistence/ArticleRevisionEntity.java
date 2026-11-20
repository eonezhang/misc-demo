package cn.tripcrm.cms.server.article.infrastructure.persistence;

import cn.tripcrm.cms.server.article.domain.AccessPolicy;
import cn.tripcrm.cms.server.article.domain.ArticleContent;
import cn.tripcrm.cms.server.article.domain.Revision;
import cn.tripcrm.cms.server.article.domain.ReviewState;
import cn.tripcrm.cms.server.article.domain.SeoMetadata;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** article_revision 表的形状（V9__create_article.sql 是唯一权威）。 */
@Entity
@Table(name = "article_revision")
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

	@Column(name = "seo_keywords", columnDefinition = "text")
	private String seoKeywords;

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

	protected ArticleRevisionEntity() {
	}

	static ArticleRevisionEntity from(Revision revision, Long articleId, SeoKeywordsCodec codec) {
		ArticleRevisionEntity entity = new ArticleRevisionEntity();
		entity.id = revision.id();
		entity.siteId = revision.siteId();
		entity.articleId = articleId;
		ArticleContent content = revision.content();
		entity.title = content.title();
		entity.summary = content.summary();
		entity.bodyMarkdown = content.bodyMarkdown();
		entity.bodyHtml = content.bodyHtml();
		entity.coverMediaId = content.coverMediaId();
		entity.accessPolicy = content.accessPolicy().name();
		entity.seoTitle = content.seo().title();
		entity.seoDescription = content.seo().description();
		entity.seoKeywords = codec.encode(content.seo().keywords());
		entity.seoShareImageId = content.seo().shareImageMediaId();
		entity.reviewState = revision.reviewState().name();
		entity.submittedAt = revision.submittedAt();
		entity.submittedBy = revision.submittedBy();
		entity.submissionNote = revision.submissionNote();
		entity.publishAt = revision.publishAt();
		entity.version = revision.version();
		entity.active = revision.active();
		entity.createdAt = revision.createdAt();
		entity.updatedAt = revision.updatedAt();
		entity.updatedBy = revision.updatedBy();
		return entity;
	}

	Long articleId() {
		return articleId;
	}

	Revision toDomain(SeoKeywordsCodec codec) {
		SeoMetadata seo = new SeoMetadata(seoTitle, seoDescription, codec.decode(seoKeywords), seoShareImageId);
		ArticleContent content = new ArticleContent(title, summary, bodyMarkdown, bodyHtml, coverMediaId,
				AccessPolicy.valueOf(accessPolicy), seo);
		return Revision.stored(id, siteId, articleId, content, ReviewState.valueOf(reviewState),
				submittedAt, submittedBy, submissionNote, publishAt, version, createdAt, updatedAt, updatedBy, active);
	}
}
