package cn.tripcrm.cms.server.domain.staff;

public abstract sealed class StaffDomainException extends RuntimeException
		permits StaffDomainException.InvalidData,
				StaffDomainException.UsernameAlreadyExists,
				StaffDomainException.PlatformPermissionNotGrantable {

	protected StaffDomainException(String message) {
		super(message);
	}

	/** 账号数据不满足领域规则；field 与 code 直接变成 HTTP 的字段级错误。 */
	public static final class InvalidData extends StaffDomainException {
		private final String field;
		private final String code;

		public InvalidData(String field, String code) {
			super(field + ": " + code);
			this.field = field;
			this.code = code;
		}

		public String field() {
			return field;
		}

		public String code() {
			return code;
		}
	}

	/** 登录用户名全局唯一：跨站点也不能重复（数据库唯一约束是最终裁定）。 */
	public static final class UsernameAlreadyExists extends StaffDomainException {
		private final String username;

		public UsernameAlreadyExists(String username) {
			super("a staff account with this username already exists: " + username);
			this.username = username;
		}

		public String username() {
			return username;
		}
	}

	/** 试图把平台级独占权限授予站点内 Role：代码层面的硬约束被触发。 */
	public static final class PlatformPermissionNotGrantable extends StaffDomainException {
		private final Permission permission;

		public PlatformPermissionNotGrantable(Permission permission) {
			super("a platform-exclusive permission cannot be granted to a site role: " + permission.code());
			this.permission = permission;
		}

		public Permission permission() {
			return permission;
		}
	}
}
