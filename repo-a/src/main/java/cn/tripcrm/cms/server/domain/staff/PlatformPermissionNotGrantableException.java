package cn.tripcrm.cms.server.domain.staff;

/** 试图把平台级独占权限授予站点内 Role：代码层面的硬约束被触发。 */
public class PlatformPermissionNotGrantableException extends RuntimeException {

	public PlatformPermissionNotGrantableException(Permission permission) {
		super("a platform-exclusive permission cannot be granted to a site role: " + permission.code());
	}
}
