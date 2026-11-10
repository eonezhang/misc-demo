package cn.tripcrm.cms.server.infrastructure.persistence.site;

import cn.tripcrm.cms.server.domain.site.SiteRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** role_permission 表的形状（V5 是唯一权威）：全局一份，角色 × 权限码。 */
@Entity
@Table(name = "role_permission")
public class RolePermissionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private SiteRole role;

	@Column(nullable = false, length = 64)
	private String permission;

	protected RolePermissionEntity() {
	}

	static RolePermissionEntity of(SiteRole role, String permission) {
		RolePermissionEntity entity = new RolePermissionEntity();
		entity.role = role;
		entity.permission = permission;
		return entity;
	}

	SiteRole role() {
		return role;
	}

	String permission() {
		return permission;
	}
}
