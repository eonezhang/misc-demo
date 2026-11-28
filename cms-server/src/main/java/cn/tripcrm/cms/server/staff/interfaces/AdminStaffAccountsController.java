package cn.tripcrm.cms.server.staff.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.staff.application.StaffAccountAdministration;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.interfaces.dto.CreateStaffAccountRequest;
import cn.tripcrm.cms.server.staff.interfaces.dto.StaffAccountResponse;
import cn.tripcrm.cms.server.staff.interfaces.dto.UpdateStaffAccountRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** 平台账号端点：不带站点段，仅 SUPER_ADMIN 可达（URL 层用平台独占权限把关）。 */
@Tag(name = "后台-账号治理", description = "平台员工账号的创建、查询、启停与密码重置（SUPER_ADMIN 独占）")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_STAFF_ACCOUNT")
@RestController
public class AdminStaffAccountsController {

	private final StaffAccountAdministration accounts;
	private final CurrentStaffAccount currentStaffAccount;
	private final StaffWebMapper mapper;

	public AdminStaffAccountsController(StaffAccountAdministration accounts,
			CurrentStaffAccount currentStaffAccount, StaffWebMapper mapper) {
		this.accounts = accounts;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "创建员工账号", description = "创建新的平台员工账号。需要平台权限：siteMembership:manage（SUPER_ADMIN 独占）。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/staff-accounts")
	public ResponseEntity<StaffAccountResponse> create(@Valid @RequestBody CreateStaffAccountRequest request,
			@Parameter(hidden = true) Authentication authentication,
			@Parameter(hidden = true) HttpServletRequest httpRequest) {
		StaffAccount created = accounts.create(request.username(), request.password(), actorId(authentication),
				clientIp(httpRequest));
		return ResponseEntity.created(URI.create("/api/admin/staff-accounts/" + created.id()))
				.body(mapper.toAccountResponse(created));
	}

	@Operation(summary = "查询员工账号列表", description = "查询全平台所有员工账号列表。需要平台权限：siteMembership:manage（SUPER_ADMIN 独占）。")
	@GetMapping("/api/admin/staff-accounts")
	public List<StaffAccountResponse> list() {
		return accounts.list().stream().map(mapper::toAccountResponse).toList();
	}

	@Operation(summary = "更新员工账号", description = "通过乐观锁修改员工账号启用状态或重置密码。需要平台权限：siteMembership:manage（SUPER_ADMIN 独占）。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PatchMapping("/api/admin/staff-accounts/{id}")
	public StaffAccountResponse update(
			@Parameter(description = "员工账号 ID", example = "1001")
			@PathVariable Long id,
			@Valid @RequestBody UpdateStaffAccountRequest request,
			@Parameter(hidden = true) Authentication authentication,
			@Parameter(hidden = true) HttpServletRequest httpRequest) {
		StaffAccount updated = accounts.update(id, request.expectedVersion(), request.enabled(), request.password(),
				actorId(authentication), clientIp(httpRequest));
		return mapper.toAccountResponse(updated);
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}

	/** 仅用于留痕；不信任可伪造的转发头。 */
	private String clientIp(HttpServletRequest request) {
		return request.getRemoteAddr();
	}
}
