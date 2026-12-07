package cn.tripcrm.cms.server.rbac.interfaces.dto;

import java.util.List;

public record RoleResponse(Long id, String code, String name, boolean builtIn, long version,
		List<String> permissions) {
}