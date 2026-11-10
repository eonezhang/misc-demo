package cn.tripcrm.cms.server.site.interfaces;

import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.site.application.SiteConfigAdministration;
import cn.tripcrm.cms.server.site.application.SiteConfigChangePage;
import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteConfigChangeResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteConfigItemResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteConfigResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteConfigUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 站点配置的后台端点。鉴权不在 URL 上：读取要求本站成员，写入还要求 siteConfig:manage，
 * 非成员统一 404；角色不持有写权限时 403。
 */
@Tag(name = "后台-站点配置", description = "站点配置的后台读取、更新与变更审计")
@SecurityRequirement(name = "SessionAuth")
@RestController
public class AdminSiteConfigController {

	private final SiteConfigAdministration configs;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminSiteConfigController(SiteConfigAdministration configs, CurrentStaffAccount currentStaffAccount) {
		this.configs = configs;
		this.currentStaffAccount = currentStaffAccount;
	}

	@Operation(summary = "读取站点配置列表", description = "读取指定站点的完整十二项配置。操作人必须是本站成员或 SUPER_ADMIN。")
	@GetMapping("/api/admin/sites/{siteCode}/config")
	public SiteConfigResponse read(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(hidden = true) Authentication authentication) {
		return SiteConfigResponse.of(siteCode,
				configs.readAsMember(siteCode, actorId(authentication)));
	}

	@Operation(summary = "更新单项站点配置", description = "通过乐观锁版本号更新指定配置项。需要本站 siteConfig:manage 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PutMapping("/api/admin/sites/{siteCode}/config/{key}")
	public SiteConfigItemResponse update(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "配置项标识键（如 site_name, site_subtitle 等）", example = "site_name")
			@PathVariable String key,
			@RequestBody SiteConfigUpdateRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		SiteConfigKey configKey = SiteConfigKey.fromCode(key)
				.orElseThrow(() -> new UnknownSiteConfigKeyException(key));
		if (request.expectedVersion() == null) {
			throw new InvalidSiteConfigRequestException("expectedVersion", "EXPECTED_VERSION_REQUIRED");
		}
		SiteConfigValue value = SiteConfigRequestMapper.toValue(configKey, request.value());
		SiteConfigItem item = configs.update(siteCode, actorId(authentication), configKey, value,
				request.expectedVersion());
		return SiteConfigItemResponse.of(configKey, item);
	}

	/** 留痕只有读：这个路径没有 PUT/DELETE 映射，状态变更会得到 405。 */
	@Operation(summary = "查询站点配置变更审计历史", description = "分页查询指定站点的配置变更留痕记录。操作人必须是本站成员或 SUPER_ADMIN。")
	@GetMapping("/api/admin/sites/{siteCode}/config-changes")
	public PageResponse<SiteConfigChangeResponse> changeHistory(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "页码（从 0 开始）", example = "0")
			@RequestParam(defaultValue = "0") int page,
			@Parameter(description = "每页大小（1-100）", example = "20")
			@RequestParam(defaultValue = "20") int size,
			@Parameter(hidden = true) Authentication authentication) {
		if (page < 0) {
			throw new InvalidSiteConfigRequestException("page", "PAGE_OUT_OF_RANGE");
		}
		if (size < 1 || size > 100) {
			throw new InvalidSiteConfigRequestException("size", "SIZE_OUT_OF_RANGE");
		}
		SiteConfigChangePage history = configs.changeHistory(siteCode, actorId(authentication), page, size);
		List<SiteConfigChangeResponse> items = history.items().stream()
				.map(SiteConfigChangeResponse::of)
				.toList();
		return PageResponse.of(items, history.total(), page, size);
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
