package cn.tripcrm.cms.server.column.interfaces;

import cn.tripcrm.cms.server.column.application.ColumnAdministration;
import cn.tripcrm.cms.server.column.interfaces.dto.ColumnNavigationResponse;
import cn.tripcrm.cms.server.site.application.SiteContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台匿名读导航树：由栏目直接生成，没有独立的菜单实体（工单 05）。
 * 站点身份来自 PublicSiteFilter 绑定的 currentSite 上下文，不从路径再解析一次；
 * 只含启用栏目并按排序给出，停用栏目对前台不可见。
 */
@Tag(name = "前台-栏目导航", description = "站点前台导航树公开读取")
@RestController
public class PublicNavigationController {

	private final ColumnAdministration columns;
	private final ColumnWebMapper mapper;

	public PublicNavigationController(ColumnAdministration columns, ColumnWebMapper mapper) {
		this.columns = columns;
		this.mapper = mapper;
	}

	@Operation(summary = "读取前台导航树", description = "匿名公开读取当前站点的启用栏目导航树结构。按排序权重升序返回，停用栏目不可见。")
	@GetMapping("/api/public/sites/{siteCode}/navigation")
	public List<ColumnNavigationResponse> navigation(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode) {
		return mapper.toNavigationResponses(columns.readPublicly(SiteContext.currentSite()).roots());
	}
}
