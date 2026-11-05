package cn.tripcrm.cms.server.application.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/** 后台登录这个用例的唯一入口：controller 只做 HTTP 映射。 */
@Service
public class StaffSessionLogin {

	private final AuthenticationManager authenticationManager;
	private final CurrentStaffAccount currentStaffAccount;
	private final AuthenticatedSessionWriter sessionWriter;

	public StaffSessionLogin(AuthenticationManager authenticationManager, CurrentStaffAccount currentStaffAccount,
			AuthenticatedSessionWriter sessionWriter) {
		this.authenticationManager = authenticationManager;
		this.currentStaffAccount = currentStaffAccount;
		this.sessionWriter = sessionWriter;
	}

	public void login(String username, String password, HttpServletRequest request, HttpServletResponse response) {
		sessionWriter.establish(authenticate(username, password), request, response);
	}

	/**
	 * 先验密码、再查停用，顺序不能换：DaoAuthenticationProvider 的停用检查发生在密码比对之前，
	 * 那样错误码就能用来枚举存在的用户名。
	 */
	private Authentication authenticate(String username, String password) {
		if (username == null || username.isBlank()) {
			throw new BadCredentialsException("a staff login needs both username and password");
		}
		Authentication authenticated = authenticationManager
				.authenticate(new UsernamePasswordAuthenticationToken(username.strip(), password));
		if (!currentStaffAccount.stillAuthorised(authenticated)) {
			throw new DisabledException("the staff account is disabled");
		}
		return authenticated;
	}
}
