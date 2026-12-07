package cn.tripcrm.cms.server.rbac.interfaces;

import cn.tripcrm.cms.server.rbac.application.PermissionCatalogQuery;
import cn.tripcrm.cms.server.rbac.application.PermissionCatalogQuery.PermissionEntry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;

@Tag(name = "后台-权限目录")
@SecurityRequirement(name = "SessionAuth")
@RestController
public class PermissionController {

	private final PermissionCatalogQuery catalog;

	public PermissionController(PermissionCatalogQuery catalog) {
		this.catalog = catalog;
	}

	@Operation(summary = "查询可授予站点角色的权限")
	@GetMapping("/api/admin/permissions")
	public List<PermissionEntry> list(Locale locale) {
		return catalog.list(locale);
	}
}