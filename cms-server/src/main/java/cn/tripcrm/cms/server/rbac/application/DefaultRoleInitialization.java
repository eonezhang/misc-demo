package cn.tripcrm.cms.server.rbac.application;

import cn.tripcrm.cms.server.rbac.domain.repository.DefaultRoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultRoleInitialization {

	private final DefaultRoleRepository roles;

	public DefaultRoleInitialization(DefaultRoleRepository roles) {
		this.roles = roles;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void initialize(long siteId) {
		roles.createForSite(siteId);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void initializeMember(long siteId, long membershipId, String roleCode) {
		roles.assignToMember(siteId, membershipId, roleCode);
	}
}