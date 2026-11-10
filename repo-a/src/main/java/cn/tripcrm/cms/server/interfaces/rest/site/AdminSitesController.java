package cn.tripcrm.cms.server.interfaces.rest.site;

import cn.tripcrm.cms.server.application.site.SiteAdministration;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.ChangeSiteEnabledRequest;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.CreateSiteRequest;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.SiteResponse;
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
@RestController
public class AdminSitesController {

	private final SiteAdministration sites;

	public AdminSitesController(SiteAdministration sites) {
		this.sites = sites;
	}

	@PostMapping("/api/admin/sites")
	public ResponseEntity<SiteResponse> create(@RequestBody CreateSiteRequest request) {
		Site created = sites.create(request.siteCode(), request.name());
		return ResponseEntity.created(URI.create("/api/admin/sites/" + created.siteCode()))
				.body(SiteResponse.of(created));
	}

	@GetMapping("/api/admin/sites")
	public List<SiteResponse> list() {
		return sites.list().stream().map(SiteResponse::of).toList();
	}

	@PatchMapping("/api/admin/sites/{siteCode}")
	public SiteResponse changeEnabled(@PathVariable String siteCode,
			@RequestBody ChangeSiteEnabledRequest request) {
		if (request.enabled() == null) {
			throw new InvalidSiteToggleException();
		}
		return SiteResponse.of(sites.changeEnabled(siteCode, request.enabled()));
	}
}
