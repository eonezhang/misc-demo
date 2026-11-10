package cn.tripcrm.cms.server.interfaces.rest.site;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.application.site.SiteMembershipAdministration;
import cn.tripcrm.cms.server.domain.site.SiteRole;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.AssignSiteMemberRequest;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.SiteMemberResponse;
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
@RestController
public class AdminSiteMembersController {

	private final SiteMembershipAdministration memberships;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminSiteMembersController(SiteMembershipAdministration memberships,
			CurrentStaffAccount currentStaffAccount) {
		this.memberships = memberships;
		this.currentStaffAccount = currentStaffAccount;
	}

	@GetMapping("/api/admin/sites/{siteCode}/members")
	public List<SiteMemberResponse> list(@PathVariable String siteCode, Authentication authentication) {
		return memberships.members(siteCode, actorId(authentication)).stream()
				.map(SiteMemberResponse::of)
				.toList();
	}

	@PostMapping("/api/admin/sites/{siteCode}/members")
	public SiteMemberResponse assign(@PathVariable String siteCode, @RequestBody AssignSiteMemberRequest request,
			Authentication authentication, HttpServletRequest httpRequest) {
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

	@DeleteMapping("/api/admin/sites/{siteCode}/members/{staffAccountId}")
	public ResponseEntity<Void> remove(@PathVariable String siteCode, @PathVariable Long staffAccountId,
			Authentication authentication, HttpServletRequest httpRequest) {
		memberships.remove(siteCode, staffAccountId, actorId(authentication), httpRequest.getRemoteAddr());
		return ResponseEntity.noContent().build();
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
