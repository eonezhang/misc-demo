package cn.tripcrm.cms.server.rbac.domain.repository;

import cn.tripcrm.cms.server.rbac.domain.Role;

import java.util.List;
import java.util.Optional;

public interface RoleRepository {

	void lockSite(long siteId);

	List<Role> findAll(long siteId);

	Optional<Role> findById(long siteId, long roleId);

	Role create(Role role);

	Role update(Role role);

	void delete(Role role);
}