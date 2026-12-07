package cn.tripcrm.cms.server.rbac.domain.repository;

public interface DefaultRoleRepository {

	void createForSite(long siteId);

	void assignToMember(long siteId, long membershipId, String roleCode);
}