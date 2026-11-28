package cn.tripcrm.cms.server.site.interfaces;

import cn.tripcrm.cms.server.site.application.SiteConfigAdministration;
import cn.tripcrm.cms.server.site.application.SiteContext;
import cn.tripcrm.cms.server.site.interfaces.dto.PublicSiteConfigResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** 站点前台匿名读配置：没有会话、没有 cookie；站点存在且启用由公开路径闸门保证。 */
@Tag(name = "前台-站点配置", description = "前台站点配置公开读取")
@RestController
public class PublicSiteConfigController {

	private final SiteConfigAdministration configs;
	private final SiteWebMapper mapper;

	public PublicSiteConfigController(SiteConfigAdministration configs, SiteWebMapper mapper) {
		this.configs = configs;
		this.mapper = mapper;
	}

	@Operation(summary = "读取前台公开配置", description = "匿名读取当前站点的十二项配置及配置状态。若站点停用或不存在统一返回 404。")
	@GetMapping("/api/public/sites/{siteCode}/config")
	public PublicSiteConfigResponse config(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode) {
		var site = SiteContext.currentSite();
		return mapper.toPublicConfigResponse(site.siteCode(), configs.readPublicly(site));
	}
}
