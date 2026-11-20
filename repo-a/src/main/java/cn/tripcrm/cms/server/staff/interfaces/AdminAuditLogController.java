package cn.tripcrm.cms.server.staff.interfaces;

import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.staff.application.StaffAuditLogPage;
import cn.tripcrm.cms.server.staff.application.StaffAuditLogQuery;
import cn.tripcrm.cms.server.staff.interfaces.dto.StaffAuditLogResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 平台审计日志：只读、跨账号，仅 SUPER_ADMIN 可达；没有写入口。 */
@Tag(name = "后台-审计日志", description = "平台敏感操作与安全事件全局审计日志（SUPER_ADMIN 独占）")
@SecurityRequirement(name = "SessionAuth")
@RestController
public class AdminAuditLogController {

	private final StaffAuditLogQuery logs;

	public AdminAuditLogController(StaffAuditLogQuery logs) {
		this.logs = logs;
	}

	@Operation(summary = "分页查询平台审计日志", description = "跨账号分页检索平台安全操作审计留痕。只读、按时间倒序排列。需要平台权限：siteMembership:manage（SUPER_ADMIN 独占）。")
	@GetMapping("/api/admin/audit-logs")
	public PageResponse<StaffAuditLogResponse> list(
			@Parameter(description = "页码（从 0 开始）", example = "0")
			@RequestParam(defaultValue = "0") int page,
			@Parameter(description = "每页大小（1-100）", example = "20")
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
