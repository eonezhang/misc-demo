package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.site.domain.SiteRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** role_permission 表的形状（V5 是唯一权威）：全局一份，角色 × 权限码。 */
@Entity
@Table(name = "role_permission")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RolePermissionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private SiteRole role;

	@Column(nullable = false, length = 64)
	private String permission;

	public static RolePermissionEntity of(SiteRole role, String permission) {
		RolePermissionEntity entity = new RolePermissionEntity();
		entity.setRole(role);
		entity.setPermission(permission);
		return entity;
	}
}
