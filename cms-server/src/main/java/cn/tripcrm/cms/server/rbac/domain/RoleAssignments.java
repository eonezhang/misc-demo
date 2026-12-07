package cn.tripcrm.cms.server.rbac.domain;

import java.util.Set;

public record RoleAssignments(long membershipId, long version, Set<Long> roleIds) {

	public RoleAssignments {
		roleIds = Set.copyOf(roleIds);
	}
}