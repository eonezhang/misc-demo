package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.site.domain.SiteMembership;
import cn.tripcrm.cms.server.site.domain.SiteRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** site_membership 表的形状（V3__create_site_membership.sql 是唯一权威）。 */
@Entity
@Table(name = "site_membership")
public class SiteMembershipEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(name = "staff_account_id", nullable = false)
	private Long staffAccountId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private SiteRole role;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected SiteMembershipEntity() {
	}

	static SiteMembershipEntity from(SiteMembership membership) {
		SiteMembershipEntity entity = new SiteMembershipEntity();
		entity.id = membership.id();
		entity.siteId = membership.siteId();
		entity.staffAccountId = membership.staffAccountId();
		entity.role = membership.role();
		entity.createdAt = membership.createdAt();
		return entity;
	}

	SiteMembership toDomain() {
		return SiteMembership.stored(id, siteId, staffAccountId, role, createdAt);
	}
}
