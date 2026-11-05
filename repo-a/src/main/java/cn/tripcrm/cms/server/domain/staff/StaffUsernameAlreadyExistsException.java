package cn.tripcrm.cms.server.domain.staff;

/** 登录用户名全局唯一：跨站点也不能重复（数据库唯一约束是最终裁定）。 */
public class StaffUsernameAlreadyExistsException extends RuntimeException {

	public StaffUsernameAlreadyExistsException(String username) {
		super("a staff account with this username already exists: " + username);
	}
}
