package cn.tripcrm.cms.server.domain.site;

import java.time.Instant;
import java.util.Objects;

/**
 * 站点聚合根（ADR-0001）：siteCode 全局唯一、名称、启停开关、创建时间。
 * 不做物理删除，只能停用；不可变，且不含任何框架类型。
 */
public final class Site {

	// 与 V2__create_site.sql 的列宽一致：在领域边界挡住超长输入，
	// 免得它落到数据库变成完整性错误、被误判成 409 或漏成 500。
	private static final int MAX_SITE_CODE_LENGTH = 64;
	private static final int MAX_NAME_LENGTH = 200;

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
		return withEnabled(true);
	}

	public Site disable() {
		return withEnabled(false);
	}

	private Site withEnabled(boolean enabled) {
		return new Site(id, siteCode, name, enabled, createdAt);
	}

	private static String requireCode(String siteCode) {
		if (siteCode == null || siteCode.isBlank()) {
			throw new SiteDomainException.InvalidData("a site needs a siteCode");
		}
		String trimmed = siteCode.trim();
		if (trimmed.length() > MAX_SITE_CODE_LENGTH) {
			throw new SiteDomainException.InvalidData("a siteCode is at most " + MAX_SITE_CODE_LENGTH + " characters");
		}
		return trimmed;
	}

	private static String requireName(String name) {
		if (name == null || name.isBlank()) {
			throw new SiteDomainException.InvalidData("a site needs a name");
		}
		String trimmed = name.trim();
		if (trimmed.length() > MAX_NAME_LENGTH) {
			throw new SiteDomainException.InvalidData("a site name is at most " + MAX_NAME_LENGTH + " characters");
		}
		return trimmed;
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
