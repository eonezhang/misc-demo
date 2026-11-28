package cn.tripcrm.cms.server.site.interfaces;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.site.application.SiteConfigChangeView;
import cn.tripcrm.cms.server.site.application.SiteMemberView;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;
import cn.tripcrm.cms.server.site.interfaces.dto.PublicSiteConfigResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.PublicSiteResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.RolePermissionResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteConfigChangeResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteConfigItemResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteConfigResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteMemberResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteRoleIdentityResponse;
import cn.tripcrm.cms.server.staff.application.RolePermissionView;
import cn.tripcrm.cms.server.staff.application.StaffIdentity;
import cn.tripcrm.cms.server.staff.domain.Permission;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Mapper(config = CmsMapperConfig.class)
public interface SiteWebMapper {

	SiteResponse toResponse(Site site);

	PublicSiteResponse toPublicResponse(Site site);

	SiteMemberResponse toMemberResponse(SiteMemberView view);

	RolePermissionResponse toRoleResponse(RolePermissionView view);

	SiteRoleIdentityResponse toRoleIdentityResponse(StaffIdentity.SiteRoleIdentity identity);

	@Mapping(target = "key", source = "key")
	@Mapping(target = "oldValue", expression = "java(view.oldValue() == null ? null : renderConfigValue(view.oldValue()))")
	@Mapping(target = "newValue", expression = "java(renderConfigValue(view.newValue()))")
	SiteConfigChangeResponse toChangeResponse(SiteConfigChangeView view);

	default String mapConfigKey(SiteConfigKey key) {
		return key == null ? null : key.code();
	}

	default SiteConfigItemResponse toConfigItemResponse(SiteConfigKey key, SiteConfigItem item) {
		return new SiteConfigItemResponse(key.code(), renderConfigValue(item.value()), true,
				item.version(), item.updatedAt());
	}

	default SiteConfigItemResponse unconfiguredItem(SiteConfigKey key) {
		return new SiteConfigItemResponse(key.code(), absentConfigValue(key), false, 0, null);
	}

	default SiteConfigResponse toConfigResponse(String siteCode, List<SiteConfigItem> configured) {
		Map<SiteConfigKey, SiteConfigItem> byKey = configured.stream()
				.collect(Collectors.toMap(SiteConfigItem::key, Function.identity()));
		List<SiteConfigItemResponse> items = Arrays.stream(SiteConfigKey.values())
				.map(key -> byKey.containsKey(key)
						? toConfigItemResponse(key, byKey.get(key))
						: unconfiguredItem(key))
				.toList();
		return new SiteConfigResponse(siteCode, items);
	}

	default PublicSiteConfigResponse toPublicConfigResponse(String siteCode, List<SiteConfigItem> configuredItems) {
		Map<SiteConfigKey, SiteConfigItem> byKey = configuredItems.stream()
				.collect(Collectors.toMap(SiteConfigItem::key, Function.identity()));
		Map<String, Object> values = new LinkedHashMap<>();
		Map<String, Boolean> configured = new LinkedHashMap<>();
		Arrays.stream(SiteConfigKey.values()).forEach(key -> {
			SiteConfigItem item = byKey.get(key);
			configured.put(key.code(), item != null);
			values.put(key.code(),
					item == null ? absentConfigValue(key) : renderConfigValue(item.value()));
		});
		return new PublicSiteConfigResponse(siteCode, values, configured);
	}

	default List<String> mapPermissions(Set<Permission> permissions) {
		return permissions.stream().map(Permission::code).sorted().toList();
	}

	default Object renderConfigValue(SiteConfigValue value) {
		return switch (value) {
			case SiteConfigValue.Text text -> text.value();
			case SiteConfigValue.WholeNumber number -> number.value();
			case SiteConfigValue.TextList list -> list.values();
		};
	}

	default Object absentConfigValue(SiteConfigKey key) {
		return key.valueKind() == SiteConfigKey.ValueKind.TEXT_LIST ? List.of() : null;
	}
}
