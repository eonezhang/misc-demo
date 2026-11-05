package cn.tripcrm.cms.server.domain.site;

import cn.tripcrm.cms.server.domain.staff.Permission;

import java.time.Instant;
import java.util.Objects;

/**
 * 一个后台账号与一个站点的关系，携带该账号在这个站点上的角色（GLOSSARY: SiteMembership）。
 * 同一个人可以在不同站点持有不同角色；没有成员关系就看不见这个站点，统一 404。
 */
public final class SiteMembership {

	private final Long id;
	private final Long siteId;
	private final Long staffAccountId;
	private final SiteRole role;
	private final Instant createdAt;

	private SiteMembership(Long id, Long siteId, Long staffAccountId, SiteRole role, Instant createdAt) {
		this.id = id;
		this.siteId = siteId;
		this.staffAccountId = staffAccountId;
		this.role = role;
		this.createdAt = createdAt;
	}

	public static SiteMembership stored(Long id, Long siteId, Long staffAccountId, SiteRole role,
			Instant createdAt) {
		return new SiteMembership(Objects.requireNonNull(id, "id"), Objects.requireNonNull(siteId, "siteId"),
				Objects.requireNonNull(staffAccountId, "staffAccountId"), Objects.requireNonNull(role, "role"),
				Objects.requireNonNull(createdAt, "createdAt"));
	}

	public Long id() {
		return id;
	}

	public Long siteId() {
		return siteId;
	}

	public Long staffAccountId() {
		return staffAccountId;
	}

	public SiteRole role() {
		return role;
	}

	/** 这个账号在这个站点上是否持有某项权限；判定只看 Permission，不看角色名。 */
	public boolean grants(Permission permission) {
		return role.grants(permission);
	}

	public Instant createdAt() {
		return createdAt;
	}
}
