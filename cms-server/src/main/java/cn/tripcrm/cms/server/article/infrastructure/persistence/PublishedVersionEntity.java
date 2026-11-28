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

/** published_version 表的形状（V11__publication_visibility_and_view_count.sql 是唯一权威）。 */
@Entity
@Table(name = "published_version")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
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

	@Convert(converter = SeoKeywordsConverter.class)
	@Column(name = "seo_keywords", columnDefinition = "text")
	private List<String> seoKeywords;

	@Column(name = "seo_share_image_id")
	private Long seoShareImageId;

	@Column(name = "published_at", nullable = false)
	private Instant publishedAt;

	@Column(name = "superseded_at")
	private Instant supersededAt;
}
