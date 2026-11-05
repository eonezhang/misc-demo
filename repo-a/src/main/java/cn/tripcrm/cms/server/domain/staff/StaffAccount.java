package cn.tripcrm.cms.server.domain.staff;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 后台账号：全局唯一，只能进后台。账号不做物理删除，只能停用（ADR-0004）。
 */
@Entity
@Table(name = "staff_account")
public class StaffAccount {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 64)
	private String username;

	@Column(name = "password_hash", nullable = false, length = 100)
	private String passwordHash;

	@Column(nullable = false)
	private boolean enabled;

	@Enumerated(EnumType.STRING)
	@Column(name = "platform_role", length = 32)
	private PlatformRole platformRole;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected StaffAccount() {
	}

	private StaffAccount(String username, String passwordHash, PlatformRole platformRole, Instant createdAt) {
		this.username = username;
		this.passwordHash = passwordHash;
		this.platformRole = platformRole;
		this.createdAt = createdAt;
		this.enabled = true;
	}

	public static StaffAccount withHashedPassword(String username, String passwordHash,
			PlatformRole platformRole, Instant createdAt) {
		Objects.requireNonNull(platformRole, "platformRole");
		Objects.requireNonNull(createdAt, "createdAt");
		if (username == null || username.isBlank()) {
			throw new IllegalArgumentException("a staff account needs a login username");
		}
		if (passwordHash == null || passwordHash.isBlank()) {
			throw new IllegalArgumentException("a staff account needs a hashed password, not an empty one");
		}
		return new StaffAccount(username.trim(), passwordHash, platformRole, createdAt);
	}

	/** 停用而非删除：留痕里的人必须永远指向一个真实存在过的账号（ADR-0004）。 */
	public void disable() {
		this.enabled = false;
	}

	/** 站点内的 Permission 由成员关系授予（工单 04）；平台级账号的权力在这里。 */
	public Set<Permission> permissions() {
		return platformRole == null ? EnumSet.noneOf(Permission.class) : platformRole.permissions();
	}

	/** 会话里与响应里都用这套稳定的权限码字符串，判定只看 Permission。 */
	public List<String> permissionCodes() {
		return permissions().stream().map(Permission::code).sorted().toList();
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
