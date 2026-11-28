package cn.tripcrm.cms.server.common.security;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.staff.application.StaffAuditTrail;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.staff.domain.StaffAuditEventType;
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
	private final StaffAccountRepository accounts;
	private final StaffAuditTrail audit;
	private final LoginThrottle throttle;

	public StaffSessionLogin(AuthenticationManager authenticationManager, CurrentStaffAccount currentStaffAccount,
			AuthenticatedSessionWriter sessionWriter, StaffAccountRepository accounts, StaffAuditTrail audit,
			LoginThrottle throttle) {
		this.authenticationManager = authenticationManager;
		this.currentStaffAccount = currentStaffAccount;
		this.sessionWriter = sessionWriter;
		this.accounts = accounts;
		this.audit = audit;
		this.throttle = throttle;
	}

	public void login(String username, String password, HttpServletRequest request, HttpServletResponse response) {
		String normalized = normalize(username);
		String clientIp = request.getRemoteAddr();
		if (trackable(normalized) && throttle.isLocked(normalized, clientIp)) {
			record(StaffAuditEventType.LOGIN_LOCKED, normalized, clientIp);
			throw new BusinessException(CommonErrorCode.LOGIN_LOCKED);
		}
		try {
			Authentication authenticated = authenticate(normalized, password);
			sessionWriter.establish(authenticated, request, response);
			StaffAccount account = currentStaffAccount.requireAccountBehind(authenticated);
			throttle.clear(normalized, clientIp);
			audit.record(StaffAuditEventType.LOGIN_SUCCEEDED, account, account.id(), account.username(), clientIp);
		} catch (BadCredentialsException rejected) {
			recordFailure(normalized, clientIp);
			throw rejected;
		} catch (DisabledException rejected) {
			// 密码已经验证通过，不是一次猜测，因此进留痕但不计入穷举计数。
			record(StaffAuditEventType.LOGIN_FAILED, normalized, clientIp);
			throw rejected;
		}
	}

	public void logout(HttpServletRequest request, HttpServletResponse response) {
		sessionWriter.terminate(request, response);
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
				.authenticate(new UsernamePasswordAuthenticationToken(username, password));
		if (!currentStaffAccount.stillAuthorised(authenticated)) {
			throw new DisabledException("the staff account is disabled");
		}
		return authenticated;
	}

	private void recordFailure(String username, String clientIp) {
		boolean justLocked = trackable(username) && throttle.recordFailure(username, clientIp);
		record(StaffAuditEventType.LOGIN_FAILED, username, clientIp);
		if (justLocked) {
			record(StaffAuditEventType.LOGIN_LOCKED, username, clientIp);
		}
	}

	private void record(StaffAuditEventType eventType, String username, String clientIp) {
		if (!trackable(username)) {
			audit.record(eventType, null, null, username, clientIp);
			return;
		}
		StaffAccount subject = accounts.findByUsername(username).orElse(null);
		if (subject == null) {
			audit.record(eventType, null, null, username, clientIp);
		} else {
			audit.record(eventType, null, subject.id(), subject.username(), clientIp);
		}
	}

	private static boolean trackable(String username) {
		return username != null && !username.isBlank();
	}

	private static String normalize(String username) {
		return username == null ? null : username.strip();
	}
}
