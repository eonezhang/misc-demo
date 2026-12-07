package cn.tripcrm.cms.server.rbac.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.rbac.application.RoleAdministration;
import cn.tripcrm.cms.server.rbac.interfaces.dto.RoleCreateRequest;
import cn.tripcrm.cms.server.rbac.interfaces.dto.RoleResponse;
import cn.tripcrm.cms.server.rbac.interfaces.dto.RoleUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "后台-站点角色")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_RBAC_ROLE")
@RestController
public class SiteRolesController {

	private final RoleAdministration roles;
	private final CurrentStaffAccount currentStaffAccount;
	private final RbacWebMapper mapper;

	public SiteRolesController(RoleAdministration roles, CurrentStaffAccount currentStaffAccount, RbacWebMapper mapper) {
		this.roles = roles;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "查询本站角色")
	@GetMapping("/api/admin/sites/{siteCode}/roles")
	public List<RoleResponse> list(@PathVariable String siteCode, @Parameter(hidden = true) Authentication authentication) {
		return roles.list(siteCode, actorId(authentication)).stream().map(mapper::toResponse).toList();
	}

	@Operation(summary = "创建本站角色")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/roles")
	public ResponseEntity<RoleResponse> create(@PathVariable String siteCode, @Valid @RequestBody RoleCreateRequest request,
			@Parameter(hidden = true) Authentication authentication, @Parameter(hidden = true) HttpServletRequest http) {
		return new ResponseEntity<>(mapper.toResponse(roles.create(siteCode,
				actorId(authentication), request.code(), request.name(), mapper.parsePermissions(request.permissions()),
				http.getRemoteAddr())), HttpStatus.CREATED);
	}

	@Operation(summary = "修改本站角色")
	@SecurityRequirement(name = "CsrfToken")
	@PutMapping("/api/admin/sites/{siteCode}/roles/{roleId}")
	public RoleResponse update(@PathVariable String siteCode, @PathVariable long roleId,
			@Valid @RequestBody RoleUpdateRequest request, @Parameter(hidden = true) Authentication authentication,
			@Parameter(hidden = true) HttpServletRequest http) {
		return mapper.toResponse(roles.update(siteCode, actorId(authentication), roleId, request.expectedVersion(),
				request.name(), mapper.parsePermissions(request.permissions()), http.getRemoteAddr()));
	}

	@Operation(summary = "删除本站角色")
	@SecurityRequirement(name = "CsrfToken")
	@DeleteMapping("/api/admin/sites/{siteCode}/roles/{roleId}")
	public ResponseEntity<Void> delete(@PathVariable String siteCode, @PathVariable long roleId,
			@RequestParam long expectedVersion, @Parameter(hidden = true) Authentication authentication,
			@Parameter(hidden = true) HttpServletRequest http) {
		roles.delete(siteCode, actorId(authentication), roleId, expectedVersion, http.getRemoteAddr());
		return ResponseEntity.noContent().build();
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}