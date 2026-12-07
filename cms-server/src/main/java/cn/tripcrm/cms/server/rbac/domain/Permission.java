package cn.tripcrm.cms.server.rbac.domain;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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
	TOPIC_CREATE("topic:create"),
	TOPIC_UPDATE("topic:update"),
	TOPIC_SUBMIT("topic:submit"),
	TOPIC_WITHDRAW_SUBMISSION("topic:withdrawSubmission"),
	TOPIC_APPROVE("topic:approve"),
	TOPIC_REJECT("topic:reject"),
	TOPIC_WITHDRAW("topic:withdraw"),
	TOPIC_CANCEL_SCHEDULED_PUBLICATION("topic:cancelScheduledPublication"),
	TOPIC_DELETE("topic:delete"),
	TOPIC_READ_ANY("topic:readAny"),
	TOPIC_READ_HISTORY("topic:readHistory"),
	TAG_ATTACH("tag:attach"),
	TAG_RENAME("tag:rename"),
	TAG_MERGE("tag:merge"),
	TAG_DEACTIVATE("tag:deactivate"),
	TAG_DELETE("tag:delete"),
	COLUMN_MANAGE("column:manage"),
	SITE_CONFIG_MANAGE("siteConfig:manage"),
	STAFF_ACCOUNT_MANAGE("staffAccount:manage"),
	ROLE_MANAGE("role:manage"),
	MEDIA_UPLOAD("media:upload"),
	MEDIA_DELETE("media:delete"),
	MEDIA_READ_ANY("media:readAny"),
	REVIEW_RECORD_READ("reviewRecord:read"),
	WECHAT_READ("wechat:read"),
	WECHAT_SYNC("wechat:sync"),
	WECHAT_PUBLISH("wechat:publish"),
	WECHAT_IMPORT("wechat:import"),
	WECHAT_ACCOUNT_MANAGE("wechat:accountManage"),

	SITE_CREATE("site:create", true),
	SITE_DISABLE("site:disable", true),
	SITE_MEMBERSHIP_MANAGE("siteMembership:manage", true);

	private static final Map<String, Permission> BY_CODE = Arrays.stream(values())
			.collect(Collectors.toUnmodifiableMap(Permission::code, Function.identity()));

	private static final Set<Permission> PLATFORM_EXCLUSIVE = Collections.unmodifiableSet(
			Arrays.stream(values())
					.filter(Permission::platformExclusive)
					.collect(() -> EnumSet.noneOf(Permission.class), Set::add, Set::addAll));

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
		return code == null ? Optional.empty() : Optional.ofNullable(BY_CODE.get(code));
	}

	/** 全部平台级独占权限点：角色到权限映射写入前据此校验。 */
	public static Set<Permission> platformExclusivePermissions() {
		return PLATFORM_EXCLUSIVE;
	}
}
