package cn.tripcrm.cms.server.site.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * 站点聚合根（ADR-0001）：siteCode 全局唯一、名称、启停开关、创建时间。
 * 不做物理删除，只能停用；不可变，且不含任何框架类型。
 * 规范构造器供持久化映射还原；新建站点请使用 {@link #create}。
 */
public record Site(Long id, String siteCode, String name, boolean enabled, Instant createdAt) {

	// 与 V2__create_site.sql 的列宽一致：在领域边界挡住超长输入，
	// 免得它落到数据库变成完整性错误、被误判成 409 或漏成 500。
	public static final int MAX_SITE_CODE_LENGTH = SiteCode.MAX_LENGTH;
	public static final int MAX_NAME_LENGTH = SiteName.MAX_LENGTH;

	public Site {
		Objects.requireNonNull(siteCode, "siteCode");
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(createdAt, "createdAt");
	}

	/** 新建站点：必填只有标识与名称，其余配置后补（工单 03）；默认启用。 */
	public static Site create(String siteCode, String name, Instant createdAt) {
		return new Site(null, new SiteCode(siteCode).value(), new SiteName(name).value(), true,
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
}
