package cn.tripcrm.cms.server.homepage.interfaces;

import cn.tripcrm.cms.server.article.interfaces.ArticleWebMapper;
import cn.tripcrm.cms.server.article.interfaces.dto.PublicArticleSummaryResponse;
import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.homepage.application.HomepageLayoutCommand;
import cn.tripcrm.cms.server.homepage.application.HomepageLayoutView;
import cn.tripcrm.cms.server.homepage.application.PublicHomepageView;
import cn.tripcrm.cms.server.homepage.interfaces.dto.HomepageLayoutResponse;
import cn.tripcrm.cms.server.homepage.interfaces.dto.PublicHomepageResponse;
import cn.tripcrm.cms.server.homepage.interfaces.dto.UpdateHomepageLayoutRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class, uses = ArticleWebMapper.class)
public interface HomepageWebMapper {

	HomepageLayoutCommand toCommand(UpdateHomepageLayoutRequest request);

	HomepageLayoutCommand.ModuleCommand toModuleCommand(UpdateHomepageLayoutRequest.ModuleRequest request);

	HomepageLayoutCommand.ArticleCommand toArticleCommand(UpdateHomepageLayoutRequest.ArticleRequest request);

	HomepageLayoutResponse toLayoutResponse(HomepageLayoutView view);

	HomepageLayoutResponse.Module toLayoutModule(HomepageLayoutView.ModuleView view);

	HomepageLayoutResponse.Article toLayoutArticle(HomepageLayoutView.ArticleView view);

	PublicHomepageResponse toPublicResponse(PublicHomepageView view);

	PublicHomepageResponse.Module toPublicModule(PublicHomepageView.ModuleView view);

	@Mapping(target = ".", source = "article")
	@Mapping(target = "banner", source = "banner")
	PublicArticleSummaryResponse toPublicSummary(PublicHomepageView.ArticleItem item);
}
