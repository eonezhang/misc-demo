package cn.tripcrm.cms.server.infrastructure.persistence.site;

import cn.tripcrm.cms.server.domain.site.SiteConfigChange;
import cn.tripcrm.cms.server.domain.site.SiteConfigKey;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** site_config_change 表的形状（V4__create_site_config.sql 是唯一权威）。 */
@Entity
@Table(name = "site_config_change")
public class SiteConfigChangeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(name = "config_key", nullable = false, length = 64)
	private String configKey;

	@Column(name = "old_value_json", columnDefinition = "text")
	private String oldValueJson;

	@Column(name = "new_value_json", nullable = false, columnDefinition = "text")
	private String newValueJson;

	@Column(name = "changed_by", nullable = false)
	private long changedBy;

	@Column(name = "changed_at", nullable = false)
	private Instant changedAt;

	protected SiteConfigChangeEntity() {
	}

	static SiteConfigChangeEntity from(Long siteId, SiteConfigChange change, String oldValueJson,
			String newValueJson) {
		SiteConfigChangeEntity entity = new SiteConfigChangeEntity();
		entity.siteId = siteId;
		entity.configKey = change.key().code();
		entity.oldValueJson = oldValueJson;
		entity.newValueJson = newValueJson;
		entity.changedBy = change.changedBy();
		entity.changedAt = change.changedAt();
		return entity;
	}

	SiteConfigChange toDomain(SiteConfigValueCodec codec) {
		SiteConfigKey key = SiteConfigKey.fromCode(configKey)
				.orElseThrow(() -> new IllegalStateException("stored site config key is unknown: " + configKey));
		return new SiteConfigChange(key,
				oldValueJson == null ? null : codec.decode(oldValueJson, key),
				codec.decode(newValueJson, key), changedBy, changedAt);
	}
}
