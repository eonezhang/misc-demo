package cn.tripcrm.cms.server.rbac.interfaces.dto;

import java.util.Set;

public record RoleAssignmentsResponse(long membershipId, long version, Set<Long> roleIds) {
}