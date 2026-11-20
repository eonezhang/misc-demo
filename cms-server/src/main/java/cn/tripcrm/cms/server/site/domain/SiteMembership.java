package cn.tripcrm.cms.server.site.domain;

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

	/** 新成员关系：还没有标识，落库后才会有。 */
	public static SiteMembership create(Long siteId, Long staffAccountId, SiteRole role, Instant createdAt) {
		return new SiteMembership(null, Objects.requireNonNull(siteId, "siteId"),
				Objects.requireNonNull(staffAccountId, "staffAccountId"), Objects.requireNonNull(role, "role"),
				Objects.requireNonNull(createdAt, "createdAt"));
	}

	public static SiteMembership stored(Long id, Long siteId, Long staffAccountId, SiteRole role,
			Instant createdAt) {
		return new SiteMembership(Objects.requireNonNull(id, "id"), Objects.requireNonNull(siteId, "siteId"),
				Objects.requireNonNull(staffAccountId, "staffAccountId"), Objects.requireNonNull(role, "role"),
				Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 调整某人在这个站点内的角色；站点与账号不变。 */
	public SiteMembership withRole(SiteRole role) {
		return new SiteMembership(id, siteId, staffAccountId, Objects.requireNonNull(role, "role"), createdAt);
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

	public Instant createdAt() {
		return createdAt;
	}
}
