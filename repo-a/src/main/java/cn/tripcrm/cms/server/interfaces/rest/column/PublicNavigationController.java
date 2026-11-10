package cn.tripcrm.cms.server.interfaces.rest.column;

import cn.tripcrm.cms.server.application.column.ColumnAdministration;
import cn.tripcrm.cms.server.application.site.SiteContext;
import cn.tripcrm.cms.server.interfaces.rest.column.dto.ColumnNavigationResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台匿名读导航树：由栏目直接生成，没有独立的菜单实体（工单 05）。
 * 站点身份来自 PublicSiteFilter 绑定的 currentSite 上下文，不从路径再解析一次；
 * 只含启用栏目并按排序给出，停用栏目对前台不可见。
 */
@RestController
public class PublicNavigationController {

	private final ColumnAdministration columns;

	public PublicNavigationController(ColumnAdministration columns) {
		this.columns = columns;
	}

	@GetMapping("/api/public/sites/{siteCode}/navigation")
	public List<ColumnNavigationResponse> navigation() {
		return ColumnNavigationResponse.ofAll(columns.readPublicly(SiteContext.currentSite()));
	}
}
