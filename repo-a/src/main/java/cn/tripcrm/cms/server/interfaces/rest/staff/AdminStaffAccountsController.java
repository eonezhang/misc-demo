package cn.tripcrm.cms.server.interfaces.rest.staff;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.application.staff.StaffAccountAdministration;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.interfaces.rest.staff.dto.CreateStaffAccountRequest;
import cn.tripcrm.cms.server.interfaces.rest.staff.dto.StaffAccountResponse;
import cn.tripcrm.cms.server.interfaces.rest.staff.dto.UpdateStaffAccountRequest;
import jakarta.servlet.http.HttpServletRequest;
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
@RestController
public class AdminStaffAccountsController {

	private final StaffAccountAdministration accounts;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminStaffAccountsController(StaffAccountAdministration accounts,
			CurrentStaffAccount currentStaffAccount) {
		this.accounts = accounts;
		this.currentStaffAccount = currentStaffAccount;
	}

	@PostMapping("/api/admin/staff-accounts")
	public ResponseEntity<StaffAccountResponse> create(@RequestBody CreateStaffAccountRequest request,
			Authentication authentication, HttpServletRequest httpRequest) {
		StaffAccount created = accounts.create(request.username(), request.password(), actorId(authentication),
				clientIp(httpRequest));
		return ResponseEntity.created(URI.create("/api/admin/staff-accounts/" + created.id()))
				.body(StaffAccountResponse.of(created));
	}

	@GetMapping("/api/admin/staff-accounts")
	public List<StaffAccountResponse> list() {
		return accounts.list().stream().map(StaffAccountResponse::of).toList();
	}

	@PatchMapping("/api/admin/staff-accounts/{id}")
	public StaffAccountResponse update(@PathVariable Long id, @RequestBody UpdateStaffAccountRequest request,
			Authentication authentication, HttpServletRequest httpRequest) {
		if (request.expectedVersion() == null) {
			throw new InvalidStaffAccountRequestException("expectedVersion", "EXPECTED_VERSION_REQUIRED");
		}
		StaffAccount updated = accounts.update(id, request.expectedVersion(), request.enabled(), request.password(),
				actorId(authentication), clientIp(httpRequest));
		return StaffAccountResponse.of(updated);
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}

	/** 仅用于留痕；不信任可伪造的转发头。 */
	private String clientIp(HttpServletRequest request) {
		return request.getRemoteAddr();
	}
}
