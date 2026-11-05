package cn.tripcrm.cms.server.domain.site;

import java.time.Instant;
import java.util.Objects;

/**
 * 站点聚合根（ADR-0001）：siteCode 全局唯一、名称、启停开关、创建时间。
 * 不做物理删除，只能停用；不可变，且不含任何框架类型。
 */
public final class Site {

	private final Long id;
	private final String siteCode;
	private final String name;
	private final boolean enabled;
	private final Instant createdAt;

	private Site(Long id, String siteCode, String name, boolean enabled, Instant createdAt) {
		this.id = id;
		this.siteCode = siteCode;
		this.name = name;
		this.enabled = enabled;
		this.createdAt = createdAt;
	}

	/** 新建站点：必填只有标识与名称，其余配置后补（工单 03）；默认启用。 */
	public static Site create(String siteCode, String name, Instant createdAt) {
		return new Site(null, requireCode(siteCode), requireName(name), true,
				Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 从存储里还原出来的站点。 */
	public static Site stored(Long id, String siteCode, String name, boolean enabled, Instant createdAt) {
		return new Site(Objects.requireNonNull(id, "id"), requireCode(siteCode), requireName(name), enabled,
				Objects.requireNonNull(createdAt, "createdAt"));
	}

	public Site enable() {
		return new Site(id, siteCode, name, true, createdAt);
	}

	public Site disable() {
		return new Site(id, siteCode, name, false, createdAt);
	}

	private static String requireCode(String siteCode) {
		if (siteCode == null || siteCode.isBlank()) {
			throw new InvalidSiteDataException("a site needs a siteCode");
		}
		return siteCode.trim();
	}

	private static String requireName(String name) {
		if (name == null || name.isBlank()) {
			throw new InvalidSiteDataException("a site needs a name");
		}
		return name.trim();
	}

	public Long id() {
		return id;
	}

	public String siteCode() {
		return siteCode;
	}

	public String name() {
		return name;
	}

	public boolean enabled() {
		return enabled;
	}

	public Instant createdAt() {
		return createdAt;
	}
}
