package cn.tripcrm.cms.server.interfaces.rest.staff;

import cn.tripcrm.cms.server.application.security.StaffSessionLogin;
import cn.tripcrm.cms.server.interfaces.rest.staff.dto.AdminLoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminLoginController {

	private final StaffSessionLogin staffSessionLogin;

	public AdminLoginController(StaffSessionLogin staffSessionLogin) {
		this.staffSessionLogin = staffSessionLogin;
	}

	@PostMapping("/api/admin/login")
	public ResponseEntity<Void> login(@RequestBody AdminLoginRequest credentials,
			HttpServletRequest request, HttpServletResponse response) {
		staffSessionLogin.login(credentials.username(), credentials.password(), request, response);
		return ResponseEntity.ok().build();
	}
}
