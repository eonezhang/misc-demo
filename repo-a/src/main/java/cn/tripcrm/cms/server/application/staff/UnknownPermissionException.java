package cn.tripcrm.cms.server.application.staff;

/** 请求里的权限码不是权限全集中的任何一个。 */
public class UnknownPermissionException extends RuntimeException {

	public UnknownPermissionException(String permission) {
		super("unknown permission: " + permission);
	}
}
