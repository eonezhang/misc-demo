package cn.tripcrm.cms.server.site.domain;

import java.util.List;
import java.util.Optional;

/** 出站端口：账号在站点内的角色。没有记录即"不是这个站点的成员"。 */
public interface SiteMembershipRepository {

	Optional<SiteMembership> findBySiteAndStaffAccount(Long siteId, Long staffAccountId);

	List<SiteMembership> findAllBySite(Long siteId);

	List<SiteMembership> findAllByStaffAccount(Long staffAccountId);

	SiteMembership save(SiteMembership membership);

	void delete(SiteMembership membership);
}
