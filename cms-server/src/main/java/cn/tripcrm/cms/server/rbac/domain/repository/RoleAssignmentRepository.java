package cn.tripcrm.cms.server.rbac.domain.repository;

import cn.tripcrm.cms.server.rbac.domain.RoleAssignments;
import cn.tripcrm.cms.server.rbac.domain.Permission;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface RoleAssignmentRepository {

	Optional<RoleAssignments> findByAccount(long siteId, long staffAccountId);

	Map<Long, Set<Long>> roleIdsByAccount(long siteId);

	Set<Long> roleIdsOf(long siteId, long membershipId);

	Set<Permission> permissionsOf(long siteId, long staffAccountId);

	void replace(long siteId, long membershipId, long expectedVersion, Set<Long> roleIds);
}