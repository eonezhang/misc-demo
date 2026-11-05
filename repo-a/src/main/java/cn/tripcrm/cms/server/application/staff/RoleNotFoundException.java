package cn.tripcrm.cms.server.application.staff;

/** 只存在 EDITOR / AUDITOR / ADMIN 三个内置角色。 */
public class RoleNotFoundException extends RuntimeException {

	public RoleNotFoundException(String role) {
		super("no such built-in role: " + role);
	}
}
