package cn.tripcrm.cms.server.staff.interfaces;

import cn.tripcrm.cms.server.staff.application.StaffIdentityQuery;
import cn.tripcrm.cms.server.staff.interfaces.dto.StaffIdentityResponse;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminIdentityController {

	private final StaffIdentityQuery identities;

	public AdminIdentityController(StaffIdentityQuery identities) {
		this.identities = identities;
	}

	@GetMapping("/api/admin/me")
	public StaffIdentityResponse me(Authentication authentication) {
		return StaffIdentityResponse.of(identities.identityOf(authentication));
	}
}
