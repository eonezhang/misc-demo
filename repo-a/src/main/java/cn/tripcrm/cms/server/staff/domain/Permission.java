package cn.tripcrm.cms.server.staff.domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * 系统中可被授予的最小操作单位。判定只看 Permission，不看 Role 名。
 * 平台级独占权限（site:create / site:disable / siteMembership:manage）永不可授予站点内 Role。
 */
public enum Permission {

	ARTICLE_CREATE("article:create"),
	ARTICLE_UPDATE("article:update"),
	ARTICLE_SUBMIT("article:submit"),
	ARTICLE_WITHDRAW_SUBMISSION("article:withdrawSubmission"),
	ARTICLE_APPROVE("article:approve"),
	ARTICLE_REJECT("article:reject"),
	ARTICLE_WITHDRAW("article:withdraw"),
	ARTICLE_CANCEL_SCHEDULED_PUBLICATION("article:cancelScheduledPublication"),
	ARTICLE_DELETE("article:delete"),
	ARTICLE_READ_ANY("article:readAny"),
	REVISION_READ_HISTORY("revision:readHistory"),
	TAG_ATTACH("tag:attach"),
	TAG_RENAME("tag:rename"),
	TAG_MERGE("tag:merge"),
	TAG_DEACTIVATE("tag:deactivate"),
	TAG_DELETE("tag:delete"),
	COLUMN_MANAGE("column:manage"),
	SITE_CONFIG_MANAGE("siteConfig:manage"),
	STAFF_ACCOUNT_MANAGE("staffAccount:manage"),
	MEDIA_UPLOAD("media:upload"),
	MEDIA_DELETE("media:delete"),
	MEDIA_READ_ANY("media:readAny"),
	REVIEW_RECORD_READ("reviewRecord:read"),

	SITE_CREATE("site:create", true),
	SITE_DISABLE("site:disable", true),
	SITE_MEMBERSHIP_MANAGE("siteMembership:manage", true);

	private final String code;
	private final boolean platformExclusive;

	Permission(String code) {
		this(code, false);
	}

	Permission(String code, boolean platformExclusive) {
		this.code = code;
		this.platformExclusive = platformExclusive;
	}

	public String code() {
		return code;
	}

	/**
	 * 平台级独占权限只属于站点之外的 SUPER_ADMIN，永不可被授予任何站点内 Role
	 * （代码层面的硬约束，由 SiteRolePermissions 承载）。
	 */
	public boolean platformExclusive() {
		return platformExclusive;
	}

	public static Optional<Permission> byCode(String code) {
		if (code == null) {
			return Optional.empty();
		}
		for (Permission permission : values()) {
			if (permission.code.equals(code)) {
				return Optional.of(permission);
			}
		}
		return Optional.empty();
	}

	/** 全部平台级独占权限点：角色到权限映射写入前据此校验。 */
	public static Set<Permission> platformExclusivePermissions() {
		EnumSet<Permission> result = EnumSet.noneOf(Permission.class);
		for (Permission permission : values()) {
			if (permission.platformExclusive()) {
				result.add(permission);
			}
		}
		return Collections.unmodifiableSet(result);
	}
}
