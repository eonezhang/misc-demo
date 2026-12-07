package cn.tripcrm.cms.server.rbac.application.port;

import cn.tripcrm.cms.server.common.error.BusinessException;

public interface GovernanceActorLookup {

	GovernanceActor resolve(String siteCode, long actorId);

	BusinessException actorNotMember();

	BusinessException targetNotMember();

	record GovernanceActor(long siteId, long actorId, boolean platformAdmin) {
	}
}