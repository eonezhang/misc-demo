package cn.tripcrm.cms.server.site.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** site_config_item 表的形状（V4__create_site_config.sql 是唯一权威）。 */
@Entity
@Table(name = "site_config_item")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SiteConfigItemEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(name = "config_key", nullable = false, length = 64)
	private String configKey;

	@Column(name = "value_json", nullable = false, columnDefinition = "text")
	private String valueJson;

	@Column(nullable = false)
	private long version;

	@Column(name = "updated_by", nullable = false)
	private long updatedBy;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
