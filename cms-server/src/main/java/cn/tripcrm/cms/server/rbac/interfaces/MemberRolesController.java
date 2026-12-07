package cn.tripcrm.cms.server.rbac.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.rbac.application.RoleAssignmentService;
import cn.tripcrm.cms.server.rbac.interfaces.dto.RoleAssignmentsRequest;
import cn.tripcrm.cms.server.rbac.interfaces.dto.RoleAssignmentsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-站点成员角色")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_RBAC_ASSIGNMENT")
@RestController
public class MemberRolesController {

	private final RoleAssignmentService assignments;
	private final CurrentStaffAccount currentStaffAccount;
	private final RbacWebMapper mapper;

	public MemberRolesController(RoleAssignmentService assignments, CurrentStaffAccount currentStaffAccount,
			RbacWebMapper mapper) {
		this.assignments = assignments;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "查询成员角色")
	@GetMapping("/api/admin/sites/{siteCode}/members/{staffAccountId}/roles")
	public RoleAssignmentsResponse read(@PathVariable String siteCode, @PathVariable long staffAccountId,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toResponse(assignments.read(siteCode, actorId(authentication), staffAccountId));
	}

	@Operation(summary = "替换成员角色")
	@SecurityRequirement(name = "CsrfToken")
	@PutMapping("/api/admin/sites/{siteCode}/members/{staffAccountId}/roles")
	public RoleAssignmentsResponse replace(@PathVariable String siteCode, @PathVariable long staffAccountId,
			@Valid @RequestBody RoleAssignmentsRequest request, @Parameter(hidden = true) Authentication authentication,
			@Parameter(hidden = true) HttpServletRequest http) {
		return mapper.toResponse(assignments.replace(siteCode, actorId(authentication), staffAccountId,
				request.expectedVersion(), request.roleIds(), http.getRemoteAddr()));
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}