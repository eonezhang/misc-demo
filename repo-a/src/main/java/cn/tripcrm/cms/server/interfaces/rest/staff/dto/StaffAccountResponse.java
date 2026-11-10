package cn.tripcrm.cms.server.interfaces.rest.staff.dto;

import cn.tripcrm.cms.server.domain.staff.StaffAccount;

import java.time.Instant;

/** 账号的对外形状：永不包含密码散列。乐观锁只看 version。 */
public record StaffAccountResponse(Long staffAccountId, String username, boolean enabled, String platformRole,
		long version, Instant createdAt) {

	public static StaffAccountResponse of(StaffAccount account) {
		return new StaffAccountResponse(account.id(), account.username(), account.enabled(),
				account.platformRole() == null ? null : account.platformRole().name(),
				account.version(), account.createdAt());
	}
}
