package cn.tripcrm.cms.server.homepage.infrastructure.persistence;

import cn.tripcrm.cms.server.homepage.domain.HomepageLayout;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** homepage_layout 表的形状（V13__homepage_layout.sql 是唯一权威）。 */
@Entity
@Table(name = "homepage_layout")
public class HomepageLayoutEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(name = "layout_json", nullable = false, columnDefinition = "text")
	private String layoutJson;

	@Column(nullable = false)
	private long version;

	@Column(name = "updated_by", nullable = false)
	private long updatedBy;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected HomepageLayoutEntity() {
	}

	static HomepageLayoutEntity from(HomepageLayout layout, HomepageLayoutCodec codec) {
		HomepageLayoutEntity entity = new HomepageLayoutEntity();
		entity.id = layout.id();
		entity.siteId = layout.siteId();
		entity.layoutJson = codec.encode(layout.modules());
		entity.version = layout.version();
		entity.updatedBy = layout.updatedBy();
		entity.updatedAt = layout.updatedAt();
		return entity;
	}

	HomepageLayout toDomain(HomepageLayoutCodec codec) {
		return HomepageLayout.stored(id, siteId, codec.decode(layoutJson), version, updatedBy, updatedAt);
	}

	long version() {
		return version;
	}

	long updatedBy() {
		return updatedBy;
	}
}
