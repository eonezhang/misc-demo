package cn.tripcrm.cms.server.site.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.site.application.SiteAdministration;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.interfaces.dto.ChangeSiteEnabledRequest;
import cn.tripcrm.cms.server.site.interfaces.dto.CreateSiteRequest;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** 平台级站点端点：不带站点判别段，SUPER_ADMIN 独占（ADR-0004）。 */
@Tag(name = "后台-站点治理", description = "平台级站点创建、列表查询与启停（SUPER_ADMIN 独占）")
@SecurityRequirement(name = "SessionAuth")
@RestController
public class AdminSitesController {

	private final SiteAdministration sites;
	private final SiteWebMapper mapper;

	public AdminSitesController(SiteAdministration sites, SiteWebMapper mapper) {
		this.sites = sites;
		this.mapper = mapper;
	}

	@Operation(summary = "创建站点", description = "创建新站点。需要平台权限：site:create（SUPER_ADMIN 独占）。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@InvalidRequestCode("INVALID_SITE_REQUEST")
	@PostMapping("/api/admin/sites")
	public ResponseEntity<SiteResponse> create(@Valid @RequestBody CreateSiteRequest request) {
		Site created = sites.create(request.siteCode(), request.name());
		return ResponseEntity.created(URI.create("/api/admin/sites/" + created.siteCode()))
				.body(mapper.toResponse(created));
	}

	@Operation(summary = "查询站点列表", description = "查询全平台所有站点列表（含已停用站点）。仅需登录。")
	@GetMapping("/api/admin/sites")
	public List<SiteResponse> list() {
		return sites.list().stream().map(mapper::toResponse).toList();
	}

	@Operation(summary = "修改站点启用/停用状态", description = "启用或停用指定站点。需要平台权限：site:disable（SUPER_ADMIN 独占）。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@InvalidRequestCode("INVALID_SITE_TOGGLE")
	@PatchMapping("/api/admin/sites/{siteCode}")
	public SiteResponse changeEnabled(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Valid @RequestBody ChangeSiteEnabledRequest request) {
		return mapper.toResponse(sites.changeEnabled(siteCode, request.enabled()));
	}
}
