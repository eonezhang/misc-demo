package cn.tripcrm.cms.server.site.interfaces;

import cn.tripcrm.cms.server.site.application.SiteContext;
import cn.tripcrm.cms.server.site.interfaces.dto.PublicSiteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台入口（front-door presence probe）：本期公开接口的内容端点（首页版式、导航、文章列表、
 * 文章详情、标签页）分别属于工单 03/05/12/13，尚不存在；这里只保留一个最小入口，
 * 让"站点开关决定前台是否存在"这条不变式能在 HTTP 主接缝上被观察到（工单 02 验收项 5/6/8）。
 * 站点身份来自 PublicSiteFilter 绑定的 currentSite 上下文，不从路径再解析一次；
 * 标识缺失或站点停用在过滤器层就已被统一 404 拦下。后续内容端点都挂在同一个 {siteCode} 段下，
 * 共用这道闸门，无需再各写一遍判别逻辑。
 */
@Tag(name = "前台-站点基础", description = "站点前台入口与探活")
@RestController
public class PublicSiteController {

	private final SiteWebMapper mapper;

	public PublicSiteController(SiteWebMapper mapper) {
		this.mapper = mapper;
	}

	@Operation(summary = "站点前台探活与基础信息", description = "匿名无会话访问，用于验证站点是否存在且处于启用状态。若站点停用或不存在统一返回 404。")
	@GetMapping("/api/public/sites/{siteCode}")
	public PublicSiteResponse site(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode) {
		return mapper.toPublicResponse(SiteContext.currentSite());
	}
}
