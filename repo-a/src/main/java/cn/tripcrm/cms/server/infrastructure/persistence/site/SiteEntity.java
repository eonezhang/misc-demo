package cn.tripcrm.cms.server.infrastructure.persistence.site;

import cn.tripcrm.cms.server.domain.site.Site;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * site 表的形状（V2__create_site.sql 是唯一权威）。
 * 只有持久化需要的状态与转换，业务判断都在领域对象上。
 */
@Entity
@Table(name = "site")
public class SiteEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_code", nullable = false, length = 64)
	private String siteCode;

	@Column(nullable = false, length = 200)
	private String name;

	@Column(nullable = false)
	private boolean enabled;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected SiteEntity() {
	}

	static SiteEntity from(Site site) {
		SiteEntity entity = new SiteEntity();
		entity.id = site.id();
		entity.siteCode = site.siteCode();
		entity.name = site.name();
		entity.enabled = site.enabled();
		entity.createdAt = site.createdAt();
		return entity;
	}

	Site toDomain() {
		return Site.stored(id, siteCode, name, enabled, createdAt);
	}
}
