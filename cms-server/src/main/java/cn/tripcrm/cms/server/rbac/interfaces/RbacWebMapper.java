package cn.tripcrm.cms.server.rbac.interfaces;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.rbac.domain.Role;
import cn.tripcrm.cms.server.rbac.domain.RoleAssignments;
import cn.tripcrm.cms.server.rbac.interfaces.dto.RoleAssignmentsResponse;
import cn.tripcrm.cms.server.rbac.interfaces.dto.RoleResponse;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.rbac.domain.error.RbacErrorCode;
import org.mapstruct.Mapper;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Mapper(config = CmsMapperConfig.class)
public interface RbacWebMapper {

	RoleResponse toResponse(Role role);

	RoleAssignmentsResponse toResponse(RoleAssignments assignments);

	default List<String> mapPermissions(Set<Permission> permissions) {
		return permissions.stream().map(Permission::code).sorted().toList();
	}

	default Set<Permission> parsePermissions(List<String> codes) {
		EnumSet<Permission> permissions = EnumSet.noneOf(Permission.class);
		for (String code : codes) {
			permissions.add(Permission.byCode(code)
					.orElseThrow(() -> BusinessException.invalidField(RbacErrorCode.INVALID_ROLE_PERMISSIONS,
							"permissions", "UNKNOWN_PERMISSION")));
		}
		return permissions;
	}
}