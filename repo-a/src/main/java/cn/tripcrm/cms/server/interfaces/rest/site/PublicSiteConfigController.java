package cn.tripcrm.cms.server.interfaces.rest.site;

import cn.tripcrm.cms.server.application.site.SiteConfigAdministration;
import cn.tripcrm.cms.server.application.site.SiteContext;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.PublicSiteConfigResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 站点前台匿名读配置：没有会话、没有 cookie；站点存在且启用由公开路径闸门保证。 */
@RestController
public class PublicSiteConfigController {

	private final SiteConfigAdministration configs;

	public PublicSiteConfigController(SiteConfigAdministration configs) {
		this.configs = configs;
	}

	@GetMapping("/api/public/sites/{siteCode}/config")
	public PublicSiteConfigResponse config() {
		var site = SiteContext.currentSite();
		return PublicSiteConfigResponse.of(site.siteCode(), configs.readPublicly(site));
	}
}
