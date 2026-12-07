package cn.tripcrm.cms.server.rbac.application.port;

import cn.tripcrm.cms.server.rbac.domain.Role;

public interface RoleAudit {

	void record(String siteCode, long actorId, String clientIp, Action action, Role before, Role after);

	enum Action {
		CREATED, UPDATED, DELETED
	}
}