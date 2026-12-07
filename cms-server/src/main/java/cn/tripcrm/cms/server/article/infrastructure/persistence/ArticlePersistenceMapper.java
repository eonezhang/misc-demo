package cn.tripcrm.cms.server.article.infrastructure.persistence;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import cn.tripcrm.cms.server.article.domain.PublishedVersion;
import cn.tripcrm.cms.server.article.domain.ReviewRecord;
import cn.tripcrm.cms.server.article.domain.Revision;
import cn.tripcrm.cms.server.article.domain.value.SeoMetadata;
import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class)
public interface ArticlePersistenceMapper {

	ArticleEntity toEntity(Article article);

	Article toDomain(ArticleEntity entity);

	ReviewRecordEntity toEntity(ReviewRecord record);

	ReviewRecord toDomain(ReviewRecordEntity entity);

	@Mapping(target = "articleId", source = "articleId")
	@Mapping(target = "id", source = "revision.id")
	@Mapping(target = "siteId", source = "revision.siteId")
	@Mapping(target = "title", source = "revision.content.title")
	@Mapping(target = "summary", source = "revision.content.summary")
	@Mapping(target = "bodyMarkdown", source = "revision.content.bodyMarkdown")
	@Mapping(target = "bodyHtml", source = "revision.content.bodyHtml")
	@Mapping(target = "coverMediaId", source = "revision.content.coverMediaId")
	@Mapping(target = "accessPolicy", source = "revision.content.accessPolicy")
	@Mapping(target = "seoTitle", source = "revision.content.seo.title")
	@Mapping(target = "seoDescription", source = "revision.content.seo.description")
	@Mapping(target = "seoKeywords", source = "revision.content.seo.keywords")
	@Mapping(target = "seoShareImageId", source = "revision.content.seo.shareImageMediaId")
	@Mapping(target = "reviewState", source = "revision.reviewState")
	@Mapping(target = "submittedAt", source = "revision.submittedAt")
	@Mapping(target = "submittedBy", source = "revision.submittedBy")
	@Mapping(target = "submissionNote", source = "revision.submissionNote")
	@Mapping(target = "publishAt", source = "revision.publishAt")
	@Mapping(target = "version", source = "revision.version")
	@Mapping(target = "active", source = "revision.active")
	@Mapping(target = "createdAt", source = "revision.createdAt")
	@Mapping(target = "updatedAt", source = "revision.updatedAt")
	@Mapping(target = "updatedBy", source = "revision.updatedBy")
	ArticleRevisionEntity toEntity(Revision revision, Long articleId);

	@Mapping(target = "content", source = ".")
	Revision toDomain(ArticleRevisionEntity entity);

	@Mapping(target = "seo", source = ".")
	ArticleContent toRevisionContent(ArticleRevisionEntity entity);

	@Mapping(target = "title", source = "seoTitle")
	@Mapping(target = "description", source = "seoDescription")
	@Mapping(target = "keywords", source = "seoKeywords")
	@Mapping(target = "shareImageMediaId", source = "seoShareImageId")
	SeoMetadata toRevisionSeo(ArticleRevisionEntity entity);

	@Mapping(target = "columnId", ignore = true)
	@Mapping(target = "supersededAt", ignore = true)
	@Mapping(target = "title", source = "content.title")
	@Mapping(target = "summary", source = "content.summary")
	@Mapping(target = "bodyMarkdown", source = "content.bodyMarkdown")
	@Mapping(target = "bodyHtml", source = "content.bodyHtml")
	@Mapping(target = "coverMediaId", source = "content.coverMediaId")
	@Mapping(target = "accessPolicy", source = "content.accessPolicy")
	@Mapping(target = "seoTitle", source = "content.seo.title")
	@Mapping(target = "seoDescription", source = "content.seo.description")
	@Mapping(target = "seoKeywords", source = "content.seo.keywords")
	@Mapping(target = "seoShareImageId", source = "content.seo.shareImageMediaId")
	PublishedVersionEntity toEntity(PublishedVersion version);

	@Mapping(target = "content", source = ".")
	PublishedVersion toDomain(PublishedVersionEntity entity);

	@Mapping(target = "seo", source = ".")
	ArticleContent toPublishedContent(PublishedVersionEntity entity);

	@Mapping(target = "title", source = "seoTitle")
	@Mapping(target = "description", source = "seoDescription")
	@Mapping(target = "keywords", source = "seoKeywords")
	@Mapping(target = "shareImageMediaId", source = "seoShareImageId")
	SeoMetadata toPublishedSeo(PublishedVersionEntity entity);
}
