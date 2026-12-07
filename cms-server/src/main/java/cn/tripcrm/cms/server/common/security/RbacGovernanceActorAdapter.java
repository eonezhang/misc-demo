package cn.tripcrm.cms.server.common.security;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.rbac.application.port.GovernanceActorLookup;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteErrorCode;
import cn.tripcrm.cms.server.site.domain.SiteRepository;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import org.springframework.stereotype.Component;

@Component
public class RbacGovernanceActorAdapter implements GovernanceActorLookup {

	private final SiteRepository sites;
	private final StaffAccountRepository accounts;

	public RbacGovernanceActorAdapter(SiteRepository sites, StaffAccountRepository accounts) {
		this.sites = sites;
		this.accounts = accounts;
	}

	@Override
	public GovernanceActor resolve(String siteCode, long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new BusinessException(SiteErrorCode.SITE_NOT_FOUND));
		StaffAccount actor = accounts.findById(actorId)
				.filter(StaffAccount::enabled)
				.orElseThrow(() -> new BusinessException(CommonErrorCode.AUTHENTICATION_REQUIRED));
		return new GovernanceActor(site.id(), actorId,
				actor.permissionCodes().contains(Permission.SITE_MEMBERSHIP_MANAGE.code()));
	}

	@Override
	public BusinessException actorNotMember() {
		return new BusinessException(SiteErrorCode.SITE_NOT_FOUND);
	}

	@Override
	public BusinessException targetNotMember() {
		return new BusinessException(SiteErrorCode.MEMBER_NOT_FOUND);
	}
}