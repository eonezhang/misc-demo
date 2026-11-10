package cn.tripcrm.cms.server.interfaces.rest.homepage;

import cn.tripcrm.cms.server.application.homepage.PublicHomepageAggregation;
import cn.tripcrm.cms.server.application.site.SiteContext;
import cn.tripcrm.cms.server.interfaces.rest.homepage.dto.PublicHomepageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 站点前台匿名读首页：站点存在且启用由公开路径闸门保证；停用站点整体 404。 */
@RestController
public class PublicHomepageController {

	private final PublicHomepageAggregation aggregation;

	public PublicHomepageController(PublicHomepageAggregation aggregation) {
		this.aggregation = aggregation;
	}

	@GetMapping("/api/public/sites/{siteCode}/homepage")
	public PublicHomepageResponse homepage() {
		return PublicHomepageResponse.of(aggregation.forSite(SiteContext.currentSite()));
	}
}
