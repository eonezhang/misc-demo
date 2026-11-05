package cn.tripcrm.cms.server.domain.staff;

import java.util.List;

/** 出站端口：只增不改的账号与登录留痕。没有 update/delete 入口。 */
public interface StaffAuditLogRepository {

	StaffAuditLog append(StaffAuditLog log);

	List<StaffAuditLog> findPage(int page, int size);

	long count();
}
