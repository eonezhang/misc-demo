package cn.tripcrm.cms.server.site.interfaces;

import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.site.application.SiteMembershipAdministration;
import cn.tripcrm.cms.server.site.domain.SiteRole;
import cn.tripcrm.cms.server.site.interfaces.dto.AssignSiteMemberRequest;
import cn.tripcrm.cms.server.site.interfaces.dto.SiteMemberResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 站点成员端点。URL 层只要求登录；是否允许触达这个站点由应用层判定：
 * SUPER_ADMIN 可到任何站点，站点 ADMIN 只能到本站，非成员 404。
 */
@Tag(name = "后台-站点成员治理", description = "站点成员的归属分配与角色管理")
@SecurityRequirement(name = "SessionAuth")
@RestController
public class AdminSiteMembersController {

	private final SiteMembershipAdministration memberships;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminSiteMembersController(SiteMembershipAdministration memberships,
			CurrentStaffAccount currentStaffAccount) {
		this.memberships = memberships;
		this.currentStaffAccount = currentStaffAccount;
	}

	@Operation(summary = "查询站点成员列表", description = "查询指定站点的全部成员账号及角色。操作人必须是本站成员或 SUPER_ADMIN。")
	@GetMapping("/api/admin/sites/{siteCode}/members")
	public List<SiteMemberResponse> list(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(hidden = true) Authentication authentication) {
		return memberships.members(siteCode, actorId(authentication)).stream()
				.map(SiteMemberResponse::of)
				.toList();
	}

	@Operation(summary = "添加或调整站点成员", description = "将平台账号加入站点或调整其在该站的角色。需要本站成员管理权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/members")
	public SiteMemberResponse assign(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@RequestBody AssignSiteMemberRequest request,
			@Parameter(hidden = true) Authentication authentication,
			@Parameter(hidden = true) HttpServletRequest httpRequest) {
		if (request.staffAccountId() == null) {
			throw new InvalidSiteMembershipRequestException("staffAccountId", "STAFF_ACCOUNT_REQUIRED");
		}
		if (request.role() == null || request.role().isBlank()) {
			throw new InvalidSiteMembershipRequestException("role", "ROLE_REQUIRED");
		}
		SiteRole role = SiteRole.byName(request.role())
				.orElseThrow(() -> new InvalidSiteMembershipRequestException("role", "UNKNOWN_ROLE"));
		return SiteMemberResponse.of(memberships.assign(siteCode, request.staffAccountId(), role,
				actorId(authentication), httpRequest.getRemoteAddr()));
	}

	@Operation(summary = "移除站点成员", description = "从指定站点中移除指定成员。需要本站成员管理权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@DeleteMapping("/api/admin/sites/{siteCode}/members/{staffAccountId}")
	public ResponseEntity<Void> remove(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "待移除的员工账号 ID", example = "1001")
			@PathVariable Long staffAccountId,
			@Parameter(hidden = true) Authentication authentication,
			@Parameter(hidden = true) HttpServletRequest httpRequest) {
		memberships.remove(siteCode, staffAccountId, actorId(authentication), httpRequest.getRemoteAddr());
		return ResponseEntity.noContent().build();
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
