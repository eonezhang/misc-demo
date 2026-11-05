package cn.tripcrm.cms.server.interfaces.rest;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminIdentityController {

	private final CurrentStaffAccount currentStaffAccount;

	public AdminIdentityController(CurrentStaffAccount currentStaffAccount) {
		this.currentStaffAccount = currentStaffAccount;
	}

	@GetMapping("/api/admin/me")
	public StaffIdentityResponse me(Authentication authentication) {
		return StaffIdentityResponse.of(currentStaffAccount.requireAccountBehind(authentication));
	}
}
