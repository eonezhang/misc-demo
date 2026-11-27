package cn.tripcrm.cms.server.staff.application;

import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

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

	public Map<Long, String> resolveAll(Collection<Long> accountIds) {
		if (accountIds == null || accountIds.isEmpty()) {
			return Collections.emptyMap();
		}
		List<Long> distinctIds = accountIds.stream().filter(Objects::nonNull).distinct().toList();
		if (distinctIds.isEmpty()) {
			return Collections.emptyMap();
		}
		return Collections.unmodifiableMap(accounts.findAllById(distinctIds).stream()
				.collect(Collectors.toMap(StaffAccount::id, StaffAccount::username, (first, _) -> first)));
	}
}
