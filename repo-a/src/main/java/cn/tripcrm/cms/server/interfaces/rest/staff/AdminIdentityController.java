package cn.tripcrm.cms.server.interfaces.rest.staff;

import cn.tripcrm.cms.server.application.staff.StaffIdentityQuery;
import cn.tripcrm.cms.server.interfaces.rest.staff.dto.StaffIdentityResponse;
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
