package cn.tripcrm.cms.server.interfaces.rest.site;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.application.site.SiteConfigAdministration;
import cn.tripcrm.cms.server.application.site.SiteConfigChangePage;
import cn.tripcrm.cms.server.domain.site.SiteConfigItem;
import cn.tripcrm.cms.server.domain.site.SiteConfigKey;
import cn.tripcrm.cms.server.domain.site.SiteConfigValue;
import cn.tripcrm.cms.server.interfaces.rest.common.dto.PageResponse;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.SiteConfigChangeResponse;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.SiteConfigItemResponse;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.SiteConfigResponse;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.SiteConfigUpdateRequest;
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
@RestController
public class AdminSiteConfigController {

	private final SiteConfigAdministration configs;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminSiteConfigController(SiteConfigAdministration configs, CurrentStaffAccount currentStaffAccount) {
		this.configs = configs;
		this.currentStaffAccount = currentStaffAccount;
	}

	@GetMapping("/api/admin/sites/{siteCode}/config")
	public SiteConfigResponse read(@PathVariable String siteCode, Authentication authentication) {
		return SiteConfigResponse.of(siteCode,
				configs.readAsMember(siteCode, actorId(authentication)));
	}

	@PutMapping("/api/admin/sites/{siteCode}/config/{key}")
	public SiteConfigItemResponse update(@PathVariable String siteCode, @PathVariable String key,
			@RequestBody SiteConfigUpdateRequest request, Authentication authentication) {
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
	@GetMapping("/api/admin/sites/{siteCode}/config-changes")
	public PageResponse<SiteConfigChangeResponse> changeHistory(@PathVariable String siteCode,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			Authentication authentication) {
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
