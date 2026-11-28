package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteConfigChange;
import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteMembership;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class)
public interface SitePersistenceMapper {

	SiteEntity toEntity(Site site);

	Site toDomain(SiteEntity entity);

	SiteMembershipEntity toEntity(SiteMembership membership);

	@Mapping(target = "withRole", ignore = true)
	SiteMembership toDomain(SiteMembershipEntity entity);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "siteId", source = "siteId")
	@Mapping(target = "configKey", source = "change.key")
	@Mapping(target = "oldValueJson", expression = "java(change.oldValue() == null ? null : codec.encode(change.oldValue()))")
	@Mapping(target = "newValueJson", expression = "java(codec.encode(change.newValue()))")
	@Mapping(target = "changedBy", source = "change.changedBy")
	@Mapping(target = "changedAt", source = "change.changedAt")
	SiteConfigChangeEntity toChangeEntity(Long siteId, SiteConfigChange change, @Context SiteConfigValueCodec codec);

	default SiteConfigItem toConfigItem(SiteConfigItemEntity entity, @Context SiteConfigValueCodec codec) {
		if (entity == null) {
			return null;
		}
		SiteConfigKey key = parseConfigKey(entity.getConfigKey());
		return new SiteConfigItem(key, codec.decode(entity.getValueJson(), key),
				entity.getVersion(), entity.getUpdatedBy(), entity.getUpdatedAt());
	}

	default SiteConfigChange toConfigChange(SiteConfigChangeEntity entity, @Context SiteConfigValueCodec codec) {
		if (entity == null) {
			return null;
		}
		SiteConfigKey key = parseConfigKey(entity.getConfigKey());
		return new SiteConfigChange(key,
				entity.getOldValueJson() == null ? null : codec.decode(entity.getOldValueJson(), key),
				codec.decode(entity.getNewValueJson(), key),
				entity.getChangedBy(), entity.getChangedAt());
	}

	default String mapConfigKey(SiteConfigKey key) {
		return key == null ? null : key.code();
	}

	default SiteConfigKey parseConfigKey(String configKey) {
		return SiteConfigKey.fromCode(configKey)
				.orElseThrow(() -> new IllegalStateException("stored site config key is unknown: " + configKey));
	}
}
