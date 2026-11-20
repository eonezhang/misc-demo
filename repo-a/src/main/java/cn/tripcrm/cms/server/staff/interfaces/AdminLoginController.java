package cn.tripcrm.cms.server.staff.interfaces;

import cn.tripcrm.cms.server.common.security.StaffSessionLogin;
import cn.tripcrm.cms.server.staff.interfaces.dto.AdminLoginRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-身份认证", description = "后台员工会话登录与登出")
@RestController
public class AdminLoginController {

	private final StaffSessionLogin staffSessionLogin;

	public AdminLoginController(StaffSessionLogin staffSessionLogin) {
		this.staffSessionLogin = staffSessionLogin;
	}

	@Operation(summary = "员工登录", description = "使用账号密码进行会话登录。登录成功后写入 Redis Session Cookie，并在响应 Cookie 中下发 XSRF-TOKEN。免除 CSRF 检查。连续失败触发防爆破锁定。")
	@PostMapping("/api/admin/login")
	public ResponseEntity<Void> login(@RequestBody AdminLoginRequest credentials,
			@Parameter(hidden = true) HttpServletRequest request,
			@Parameter(hidden = true) HttpServletResponse response) {
		staffSessionLogin.login(credentials.username(), credentials.password(), request, response);
		return ResponseEntity.ok().build();
	}

	@Operation(summary = "员工登出", description = "销毁当前 Redis 会话并清除登录态。需携带有效会话与 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/logout")
	public ResponseEntity<Void> logout(@Parameter(hidden = true) HttpServletRequest request,
			@Parameter(hidden = true) HttpServletResponse response) {
		staffSessionLogin.logout(request, response);
		return ResponseEntity.noContent().build();
	}
}
