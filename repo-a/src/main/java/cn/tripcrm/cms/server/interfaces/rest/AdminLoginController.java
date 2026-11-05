package cn.tripcrm.cms.server.interfaces.rest;

import cn.tripcrm.cms.server.application.security.StaffSessionLogin;
import cn.tripcrm.cms.server.infrastructure.security.AuthenticatedSessionEstablisher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminLoginController {

	private final StaffSessionLogin staffSessionLogin;
	private final AuthenticatedSessionEstablisher sessionEstablisher;

	public AdminLoginController(StaffSessionLogin staffSessionLogin,
			AuthenticatedSessionEstablisher sessionEstablisher) {
		this.staffSessionLogin = staffSessionLogin;
		this.sessionEstablisher = sessionEstablisher;
	}

	@PostMapping("/api/admin/login")
	public ResponseEntity<Void> login(@RequestBody AdminLoginRequest credentials,
			HttpServletRequest request, HttpServletResponse response) {
		Authentication authenticated = staffSessionLogin.authenticate(credentials.username(), credentials.password());
		sessionEstablisher.establish(authenticated, request, response);
		return ResponseEntity.ok().build();
	}
}
