package cn.tripcrm.cms.server.application.security;

import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 会话 ↔ 账号只有一个对应处：过滤器、/me、登录后的复查都走这里，
 * 免得同一个"账号不见了"在不同入口有第三种解释。
 */
@Service
public class CurrentStaffAccount {

	private final StaffAccountRepository accounts;

	public CurrentStaffAccount(StaffAccountRepository accounts) {
		this.accounts = accounts;
	}

	/** 会话里的名字对应的当前账号；查不到就当作不存在。 */
	private Optional<StaffAccount> accountBehind(Authentication authentication) {
		return accounts.findByUsername(authentication.getName());
	}

	/** 授权判定用的当前事实：账号必须还在，而且没被停用。 */
	public boolean stillAuthorised(Authentication authentication) {
		return accountBehind(authentication).map(StaffAccount::enabled).orElse(false);
	}

	public StaffAccount requireAccountBehind(Authentication authentication) {
		return accountBehind(authentication)
				.orElseThrow(() -> new IllegalStateException("the session refers to an unknown staff account"));
	}
}
