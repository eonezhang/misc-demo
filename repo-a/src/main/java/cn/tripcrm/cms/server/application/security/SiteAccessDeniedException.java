package cn.tripcrm.cms.server.application.security;

/**
 * 站点级 RBAC 权限不足异常（HTTP 403）：
 * 当前员工账号是本站成员，但其持有的角色不包含当前动作所需的 Permission。
 */
public class SiteAccessDeniedException extends RuntimeException {

	public SiteAccessDeniedException() {
		super("the staff account does not hold the permission required for this action");
	}

	public SiteAccessDeniedException(String message) {
		super(message);
	}
}
