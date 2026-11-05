package cn.tripcrm.cms.server.domain.staff;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 后台账号：全局唯一，只能进后台。账号不做物理删除，只能停用（ADR-0004）。
 * 不可变，且不含任何框架类型：持久化形状在 infrastructure 的实体里。
 */
public final class StaffAccount {

	private final Long id;
	private final String username;
	private final String passwordHash;
	private final boolean enabled;
	private final PlatformRole platformRole;
	private final Instant createdAt;

	private StaffAccount(Long id, String username, String passwordHash, boolean enabled, PlatformRole platformRole,
			Instant createdAt) {
		this.id = id;
		this.username = username;
		this.passwordHash = passwordHash;
		this.enabled = enabled;
		this.platformRole = platformRole;
		this.createdAt = createdAt;
	}

	/** 新账号：还没有标识，落库后才会有。 */
	public static StaffAccount withHashedPassword(String username, String passwordHash, PlatformRole platformRole,
			Instant createdAt) {
		Objects.requireNonNull(platformRole, "platformRole");
		return new StaffAccount(null, requireUsername(username), requireHash(passwordHash), true, platformRole,
				Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 从存储里还原出来的账号。 */
	public static StaffAccount stored(Long id, String username, String passwordHash, boolean enabled,
			PlatformRole platformRole, Instant createdAt) {
		return new StaffAccount(Objects.requireNonNull(id, "id"), requireUsername(username), requireHash(passwordHash),
				enabled, platformRole, Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 停用而非删除：留痕里的人必须永远指向一个真实存在过的账号（ADR-0004）。返回副本，账号对象本身不可变。 */
	public StaffAccount disable() {
		return new StaffAccount(id, username, passwordHash, false, platformRole, createdAt);
	}

	/** 站点内的 Permission 由成员关系授予（工单 04）；平台级账号的权力在这里。 */
	private Set<Permission> permissions() {
		return platformRole == null ? EnumSet.noneOf(Permission.class) : platformRole.permissions();
	}

	/** 会话里与响应里都用这套稳定的权限码字符串，判定只看 Permission。 */
	public List<String> permissionCodes() {
		return permissions().stream().map(Permission::code).sorted().toList();
	}

	private static String requireUsername(String username) {
		if (username == null || username.isBlank()) {
			throw new IllegalArgumentException("a staff account needs a login username");
		}
		return username.trim();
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

	public Instant createdAt() {
		return createdAt;
	}
}
