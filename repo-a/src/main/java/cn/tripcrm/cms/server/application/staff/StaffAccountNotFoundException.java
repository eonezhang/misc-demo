package cn.tripcrm.cms.server.application.staff;

/** 账号不存在（账号不做物理删除，但人工清理数据库时仍要给出 404 而不是 500）。 */
public class StaffAccountNotFoundException extends RuntimeException {

	public StaffAccountNotFoundException(Long id) {
		super("no such staff account: " + id);
	}
}
