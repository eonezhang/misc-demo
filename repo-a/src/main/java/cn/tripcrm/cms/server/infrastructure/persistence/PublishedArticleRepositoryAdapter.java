package cn.tripcrm.cms.server.infrastructure.persistence;

import cn.tripcrm.cms.server.domain.article.PublicationState;
import cn.tripcrm.cms.server.domain.article.PublishedArticle;
import cn.tripcrm.cms.server.domain.article.PublishedArticleRepository;
import cn.tripcrm.cms.server.domain.article.PublishedVersion;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 线上版本的读写：当前生效版本每篇文章至多一份，发布时把原当前版本降为历史并只保留一份历史快照。
 * 前台按 slug 定位，且必须同时满足"线上状态为已上线"与"文章未软删"。
 */
@Repository
public class PublishedArticleRepositoryAdapter implements PublishedArticleRepository {

	private final ArticleJpaRepository articles;
	private final PublishedVersionJpaRepository versions;
	private final SeoKeywordsCodec codec;

	public PublishedArticleRepositoryAdapter(ArticleJpaRepository articles,
			PublishedVersionJpaRepository versions, SeoKeywordsCodec codec) {
		this.articles = articles;
		this.versions = versions;
		this.codec = codec;
	}

	@Override
	public Optional<PublishedArticle> findCurrentBySlug(Long siteId, String slug) {
		return articles.findBySiteIdAndSlugAndDeletedAtIsNull(siteId, slug)
				.map(ArticleEntity::toDomain)
				.filter(article -> article.publicationState() == PublicationState.PUBLISHED)
				.flatMap(article -> versions
						.findBySiteIdAndArticleIdAndSupersededAtIsNull(siteId, article.id())
						.map(version -> new PublishedArticle(article, version.toDomain(codec))));
	}

	@Override
	public PublishedVersion publish(PublishedVersion version) {
		versions.supersede(version.articleId(), version.publishedAt());
		versions.pruneHistory(version.articleId());
		return versions.saveAndFlush(PublishedVersionEntity.from(version, codec)).toDomain(codec);
	}
}
