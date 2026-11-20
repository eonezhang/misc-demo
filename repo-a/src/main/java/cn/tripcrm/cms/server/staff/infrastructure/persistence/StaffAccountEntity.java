package cn.tripcrm.cms.server.staff.infrastructure.persistence;

import cn.tripcrm.cms.server.staff.domain.PlatformRole;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * staff_account 表的形状（V1 + V5 是唯一权威）。
 * 只有持久化需要的状态与转换，业务判断都在领域对象上。
 */
@Entity
@Table(name = "staff_account")
public class StaffAccountEntity {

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

	@Column(nullable = false)
	private long version;

	@Column(name = "last_modified_by")
	private Long lastModifiedBy;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected StaffAccountEntity() {
	}

	static StaffAccountEntity from(StaffAccount account) {
		StaffAccountEntity entity = new StaffAccountEntity();
		entity.id = account.id();
		entity.username = account.username();
		entity.passwordHash = account.passwordHash();
		entity.enabled = account.enabled();
		entity.platformRole = account.platformRole();
		entity.version = account.version();
		entity.lastModifiedBy = account.lastModifiedBy();
		entity.createdAt = account.createdAt();
		return entity;
	}

	StaffAccount toDomain() {
		return StaffAccount.stored(id, username, passwordHash, enabled, platformRole, version, lastModifiedBy,
				createdAt);
	}
}
