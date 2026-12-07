package cn.tripcrm.cms.server.rbac.application.port;

import java.util.Set;

public interface AssignmentAudit {

	void record(String siteCode, long actorId, long targetId, String clientIp, Set<Long> before, Set<Long> after);
}