package cn.tripcrm.cms.server.application.staff;

import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import org.springframework.stereotype.Component;

/**
 * 账号用户名的通用富化解析：
 * 用于乐观锁版本冲突（409）或审计日志等场景，将领域内记录的操作者 ID 转换为外部展示用的用户名。
 */
@Component
public class StaffUsernameResolver {

	private final StaffAccountRepository accounts;

	public StaffUsernameResolver(StaffAccountRepository accounts) {
		this.accounts = accounts;
	}

	public String resolve(Long accountId) {
		return accountId == null ? null
				: accounts.findById(accountId).map(StaffAccount::username).orElse(null);
	}
}
