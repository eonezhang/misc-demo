package cn.tripcrm.cms.server.homepage.interfaces;

import cn.tripcrm.cms.server.homepage.application.PublicHomepageAggregation;
import cn.tripcrm.cms.server.homepage.interfaces.dto.PublicHomepageResponse;
import cn.tripcrm.cms.server.site.application.SiteContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** 站点前台匿名读首页：站点存在且启用由公开路径闸门保证；停用站点整体 404。 */
@Tag(name = "前台-首页内容", description = "站点前台首页模块化聚合内容匿名读取")
@RestController
public class PublicHomepageController {

	private final PublicHomepageAggregation aggregation;
	private final HomepageWebMapper mapper;

	public PublicHomepageController(PublicHomepageAggregation aggregation, HomepageWebMapper mapper) {
		this.aggregation = aggregation;
		this.mapper = mapper;
	}

	@Operation(summary = "读取前台首页聚合内容", description = "匿名无会话读取当前站点的首页模块聚合内容。支持并发抓取与超时熔断降级。停用站点或不存在统一返回 404。")
	@GetMapping("/api/public/sites/{siteCode}/homepage")
	public PublicHomepageResponse homepage(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode) {
		return mapper.toPublicResponse(aggregation.forSite(SiteContext.currentSite()));
	}
}
