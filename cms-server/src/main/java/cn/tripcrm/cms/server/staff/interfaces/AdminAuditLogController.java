package cn.tripcrm.cms.server.staff.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.staff.application.StaffAuditLogPage;
import cn.tripcrm.cms.server.staff.application.StaffAuditLogQuery;
import cn.tripcrm.cms.server.staff.interfaces.dto.AuditLogQueryParams;
import cn.tripcrm.cms.server.staff.interfaces.dto.StaffAuditLogResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 平台审计日志：只读、跨账号，仅 SUPER_ADMIN 可达；没有写入口。 */
@Tag(name = "后台-审计日志", description = "平台敏感操作与安全事件全局审计日志（SUPER_ADMIN 独占）")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_AUDIT_QUERY")
@RestController
public class AdminAuditLogController {

	private final StaffAuditLogQuery logs;
	private final StaffWebMapper mapper;

	public AdminAuditLogController(StaffAuditLogQuery logs, StaffWebMapper mapper) {
		this.logs = logs;
		this.mapper = mapper;
	}

	@Operation(summary = "分页查询平台审计日志", description = "跨账号分页检索平台安全操作审计留痕。只读、按时间倒序排列。需要平台权限：siteMembership:manage（SUPER_ADMIN 独占）。")
	@GetMapping("/api/admin/audit-logs")
	public PageResponse<StaffAuditLogResponse> list(@ParameterObject @Valid AuditLogQueryParams query) {
		StaffAuditLogPage result = logs.findPage(query.page(), query.size());
		return PageResponse.of(result.items().stream().map(mapper::toAuditLogResponse).toList(),
				result.total(), query.page(), query.size());
	}
}
