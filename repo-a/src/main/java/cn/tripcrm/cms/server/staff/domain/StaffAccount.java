package cn.tripcrm.cms.server.staff.domain;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 后台账号：全局唯一，只能进后台。账号不做物理删除，只能停用（ADR-0004）。
 * 不可变，且不含任何框架类型：持久化形状在 infrastructure 的实体里。
 * version 是乐观锁，lastModifiedBy 是上一次改动的操作人账号 id。
 */
public final class StaffAccount {

	private final Long id;
	private final String username;
	private final String passwordHash;
	private final boolean enabled;
	private final PlatformRole platformRole;
	private final long version;
	private final Long lastModifiedBy;
	private final Instant createdAt;

	private StaffAccount(Long id, String username, String passwordHash, boolean enabled, PlatformRole platformRole,
			long version, Long lastModifiedBy, Instant createdAt) {
		this.id = id;
		this.username = username;
		this.passwordHash = passwordHash;
		this.enabled = enabled;
		this.platformRole = platformRole;
		this.version = version;
		this.lastModifiedBy = lastModifiedBy;
		this.createdAt = createdAt;
	}

	/** 新账号：还没有标识，落库后才会有；版本从 0 开始，尚无人改动。 */
	public static StaffAccount withHashedPassword(String username, String passwordHash, PlatformRole platformRole,
			Instant createdAt) {
		return new StaffAccount(null, StaffUsername.of(username).value(), requireHash(passwordHash), true,
				platformRole, 0,
				null, Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 平台超管创建的普通后台账号：不属于任何站点，平台角色为空。 */
	public static StaffAccount withHashedPassword(String username, String passwordHash, Instant createdAt) {
		return withHashedPassword(username, passwordHash, null, createdAt);
	}

	/** 从存储里还原出来的账号。 */
	public static StaffAccount stored(Long id, String username, String passwordHash, boolean enabled,
			PlatformRole platformRole, long version, Long lastModifiedBy, Instant createdAt) {
		return new StaffAccount(Objects.requireNonNull(id, "id"), StaffUsername.of(username).value(),
				requireHash(passwordHash),
				enabled, platformRole, version, lastModifiedBy, Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 停用而非删除：留痕里的人必须永远指向一个真实存在过的账号（ADR-0004）。 */
	public StaffAccount disable(Long actorId) {
		return withEnabled(false, actorId);
	}

	public StaffAccount enable(Long actorId) {
		return withEnabled(true, actorId);
	}

	private StaffAccount withEnabled(boolean enabled, Long actorId) {
		return new StaffAccount(id, username, passwordHash, enabled, platformRole, version, actorId, createdAt);
	}

	/** 临时密码只由 SUPER_ADMIN 设置；散列在调用方完成，领域对象从不接触明文。 */
	public StaffAccount resetPassword(String passwordHash, Long actorId) {
		return new StaffAccount(id, username, requireHash(passwordHash), enabled, platformRole, version, actorId,
				createdAt);
	}

	/** 站点内的 Permission 由成员关系授予；平台级账号的权力在这里。 */
	private Set<Permission> permissions() {
		return platformRole == null ? EnumSet.noneOf(Permission.class) : platformRole.permissions();
	}

	/** 会话里与响应里都用这套稳定的权限码字符串，判定只看 Permission。 */
	public List<String> permissionCodes() {
		return permissions().stream().map(Permission::code).sorted().toList();
	}

	private static String requireHash(String passwordHash) {
		if (passwordHash == null || passwordHash.isBlank()) {
			throw new IllegalArgumentException("a staff account needs a hashed password, not an empty one");
		}
		return passwordHash;
	}

	public Long id() {
		return id;
	}

	public String username() {
		return username;
	}

	public String passwordHash() {
		return passwordHash;
	}

	public boolean enabled() {
		return enabled;
	}

	public PlatformRole platformRole() {
		return platformRole;
	}

	public long version() {
		return version;
	}

	public Long lastModifiedBy() {
		return lastModifiedBy;
	}

	public Instant createdAt() {
		return createdAt;
	}
}
