package cn.tripcrm.cms.server.domain.site;

import java.util.Optional;

/** 出站端口：账号在站点内的角色。没有记录即"不是这个站点的成员"。 */
public interface SiteMembershipRepository {

	Optional<SiteMembership> findBySiteAndStaffAccount(Long siteId, Long staffAccountId);
}
