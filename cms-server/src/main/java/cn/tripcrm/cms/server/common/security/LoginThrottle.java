package cn.tripcrm.cms.server.common.security;

import cn.tripcrm.cms.server.staff.domain.LoginAttemptPort;
import org.springframework.stereotype.Service;

import java.time.Duration;

/** 登录限流策略：5 分钟内失败 5 次即锁定 15 分钟；计数只按用户名存 Redis，成功即清零。 */
@Service
public class LoginThrottle {

	static final int MAX_FAILURES = 5;
	static final Duration WINDOW = Duration.ofMinutes(5);
	static final Duration LOCK = Duration.ofMinutes(15);

	private final LoginAttemptPort attempts;

	public LoginThrottle(LoginAttemptPort attempts) {
		this.attempts = attempts;
	}

	public boolean isLocked(String username) {
		return attempts.isLocked(username);
	}

	/** 返回本次失败是否刚好触发锁定；触发后当前这次仍按密码错误回应，下一次才进入锁定提示。 */
	public boolean recordFailure(String username) {
		int failures = attempts.recordFailure(username, WINDOW);
		if (failures >= MAX_FAILURES) {
			attempts.lock(username, LOCK);
			return true;
		}
		return false;
	}

	public void clear(String username) {
		attempts.clear(username);
	}
}
