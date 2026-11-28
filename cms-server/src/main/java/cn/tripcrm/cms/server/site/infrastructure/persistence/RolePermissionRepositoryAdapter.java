package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.site.domain.RolePermissionRepository;
import cn.tripcrm.cms.server.site.domain.SiteRole;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.staff.domain.SiteRolePermissions;
import org.springframework.stereotype.Repository;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Repository
public class RolePermissionRepositoryAdapter implements RolePermissionRepository {

	private final RolePermissionJpaRepository delegate;

	public RolePermissionRepositoryAdapter(RolePermissionJpaRepository delegate) {
		this.delegate = delegate;
	}

	@Override
	public Map<SiteRole, Set<Permission>> findAll() {
		Map<SiteRole, Set<Permission>> result = new EnumMap<>(SiteRole.class);
		for (SiteRole role : SiteRole.values()) {
			result.put(role, EnumSet.noneOf(Permission.class));
		}
		for (RolePermissionEntity entity : delegate.findAll()) {
			result.get(entity.getRole()).add(parse(entity.getPermission()));
		}
		return result;
	}

	@Override
	public Set<Permission> permissionsOf(SiteRole role) {
		EnumSet<Permission> permissions = EnumSet.noneOf(Permission.class);
		for (RolePermissionEntity entity : delegate.findByRole(role)) {
			permissions.add(parse(entity.getPermission()));
		}
		return permissions;
	}

	/**
	 * 整组替换在一个事务里完成：先删后插。映射本身没有历史版本，编辑就是一份新集合；
	 * 写入前已经由 {@link SiteRolePermissions} 挡住平台级独占权限。
	 */
	@Override
	public void replace(SiteRole role, SiteRolePermissions permissions) {
		delegate.deleteByRole(role);
		delegate.flush();
		List<RolePermissionEntity> rows = permissions.permissions().stream()
				.map(permission -> RolePermissionEntity.of(role, permission.code()))
				.toList();
		delegate.saveAll(rows);
	}

	private static Permission parse(String code) {
		return Permission.byCode(code)
				.orElseThrow(() -> new IllegalStateException("role_permission holds an unknown permission: " + code));
	}
}
