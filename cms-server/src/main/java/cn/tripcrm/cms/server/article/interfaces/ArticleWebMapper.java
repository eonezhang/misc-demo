package cn.tripcrm.cms.server.article.interfaces;

import cn.tripcrm.cms.server.article.application.ArticleCommand;
import cn.tripcrm.cms.server.article.application.ArticleDiffView;
import cn.tripcrm.cms.server.article.application.ArticleSnapshot;
import cn.tripcrm.cms.server.article.application.PublicArticleListItem;
import cn.tripcrm.cms.server.article.application.PublicArticleView;
import cn.tripcrm.cms.server.article.application.ReviewRecordView;
import cn.tripcrm.cms.server.article.domain.ArticleRevisionDiff;
import cn.tripcrm.cms.server.article.interfaces.dto.ArticleDiffResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.ArticleResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.ArticleSeoRequest;
import cn.tripcrm.cms.server.article.interfaces.dto.CreateArticleRequest;
import cn.tripcrm.cms.server.article.interfaces.dto.PublicArticleResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.PublicArticleSummaryResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.ReviewRecordResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.UpdateArticleRequest;
import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class)
public interface ArticleWebMapper {

	@Mapping(target = "expectedVersion", expression = "java(null)")
	ArticleCommand toCommand(CreateArticleRequest request);

	ArticleCommand toCommand(UpdateArticleRequest request);

	ArticleCommand.SeoCommand toSeoCommand(ArticleSeoRequest request);

	ArticleResponse toArticleResponse(ArticleSnapshot snapshot);

	ArticleResponse.TagView toArticleTagView(ArticleSnapshot.TagView tag);

	ArticleResponse.SeoView toArticleSeoView(ArticleSnapshot.SeoView seo);

	ArticleResponse.SubmissionView toSubmissionView(ArticleSnapshot.SubmissionView submission);

	ArticleResponse.WarningView toWarningView(ArticleSnapshot.Warning warning);

	PublicArticleResponse toPublicResponse(PublicArticleView view);

	PublicArticleResponse.TagView toPublicTagView(PublicArticleView.TagView tag);

	PublicArticleResponse.SeoView toPublicSeoView(PublicArticleView.SeoView seo);

	@Mapping(target = "banner", expression = "java(null)")
	PublicArticleSummaryResponse toSummaryResponse(PublicArticleListItem item);

	PublicArticleSummaryResponse toSummaryResponse(PublicArticleListItem item, Boolean banner);

	PublicArticleSummaryResponse.TagView toSummaryTagView(PublicArticleListItem.TagView tag);

	ReviewRecordResponse toReviewRecordResponse(ReviewRecordView view);

	@Mapping(target = "fields", source = "diff.fields")
	@Mapping(target = "tags", source = "diff.tags")
	@Mapping(target = "body", source = "diff.body")
	ArticleDiffResponse toDiffResponse(ArticleDiffView view);

	ArticleDiffResponse.ContentVersionView toContentVersionView(ArticleDiffView.ContentVersion source);

	ArticleDiffResponse.TagView toDiffTagView(ArticleDiffView.TagView tag);

	ArticleDiffResponse.TagView toDiffTagView(ArticleRevisionDiff.TagRef tag);

	ArticleDiffResponse.SeoView toDiffSeoView(ArticleDiffView.SeoView source);

	ArticleDiffResponse.FieldDiffView toFieldDiffView(ArticleRevisionDiff.FieldDifference field);

	ArticleDiffResponse.TagDiffView toTagDiffView(ArticleRevisionDiff.TagDifference tags);

	ArticleDiffResponse.BodyDiffView toBodyDiffView(ArticleRevisionDiff.BodyDifference body);

	ArticleDiffResponse.LineDiffView toLineDiffView(ArticleRevisionDiff.LineSegment segment);
}
