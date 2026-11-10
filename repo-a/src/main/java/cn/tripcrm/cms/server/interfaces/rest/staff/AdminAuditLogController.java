package cn.tripcrm.cms.server.interfaces.rest.staff;

import cn.tripcrm.cms.server.application.staff.StaffAuditLogPage;
import cn.tripcrm.cms.server.application.staff.StaffAuditLogQuery;
import cn.tripcrm.cms.server.interfaces.rest.common.dto.PageResponse;
import cn.tripcrm.cms.server.interfaces.rest.staff.dto.StaffAuditLogResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 平台审计日志：只读、跨账号，仅 SUPER_ADMIN 可达；没有写入口。 */
@RestController
public class AdminAuditLogController {

	private final StaffAuditLogQuery logs;

	public AdminAuditLogController(StaffAuditLogQuery logs) {
		this.logs = logs;
	}

	@GetMapping("/api/admin/audit-logs")
	public PageResponse<StaffAuditLogResponse> list(@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		if (page < 0) {
			throw new InvalidAuditLogQueryException("page", "PAGE_OUT_OF_RANGE");
		}
		if (size < 1 || size > 100) {
			throw new InvalidAuditLogQueryException("size", "SIZE_OUT_OF_RANGE");
		}
		StaffAuditLogPage result = logs.findPage(page, size);
		return PageResponse.of(result.items().stream().map(StaffAuditLogResponse::of).toList(),
				result.total(), page, size);
	}
}
