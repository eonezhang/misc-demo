package cn.tripcrm.cms.server.article.infrastructure.persistence;

import cn.tripcrm.cms.server.article.domain.AccessPolicy;
import cn.tripcrm.cms.server.article.domain.ArticleContent;
import cn.tripcrm.cms.server.article.domain.PublishedVersion;
import cn.tripcrm.cms.server.article.domain.SeoMetadata;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** published_version 表的形状（V11__publication_visibility_and_view_count.sql 是唯一权威）。 */
@Entity
@Table(name = "published_version")
public class PublishedVersionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(name = "article_id", nullable = false)
	private Long articleId;

	@Column(name = "revision_id", nullable = false)
	private Long revisionId;

	@Column(name = "column_id")
	private Long columnId;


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

	@Column(name = "published_at", nullable = false)
	private Instant publishedAt;

	@Column(name = "superseded_at")
	private Instant supersededAt;

	public PublishedVersionEntity() {
	}

	Long id() {
		return id;
	}

	static PublishedVersionEntity from(PublishedVersion version, SeoKeywordsCodec codec) {
		PublishedVersionEntity entity = new PublishedVersionEntity();
		entity.id = version.id();
		entity.siteId = version.siteId();
		entity.articleId = version.articleId();
		entity.revisionId = version.revisionId();
		entity.columnId = null;
		ArticleContent content = version.content();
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
		entity.publishedAt = version.publishedAt();
		return entity;
	}

	PublishedVersion toDomain(SeoKeywordsCodec codec) {
		SeoMetadata seo = new SeoMetadata(seoTitle, seoDescription, codec.decode(seoKeywords), seoShareImageId);
		ArticleContent content = new ArticleContent(title, summary, bodyMarkdown, bodyHtml, coverMediaId,
				AccessPolicy.valueOf(accessPolicy), seo);
		return new PublishedVersion(id, siteId, articleId, revisionId, content, publishedAt);
	}
}
