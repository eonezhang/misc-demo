package cn.tripcrm.cms.server.staff.application;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.staff.domain.PasswordPolicy;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.staff.domain.StaffAuditEventType;
import cn.tripcrm.cms.server.staff.domain.StaffErrorCode;
import cn.tripcrm.cms.server.staff.domain.StaffUsername;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * 平台账号治理：创建、列账号、停用/启用、设置临时密码。
 * 账号不做物理删除；每次变更都落一条只增不改的留痕。
 */
@Service
public class StaffAccountAdministration {

	private final StaffAccountRepository accounts;
	private final PasswordHasher passwordHasher;
	private final StaffAuditTrail audit;
	private final Clock clock;
	private final PasswordPolicy passwordPolicy = new PasswordPolicy();

	public StaffAccountAdministration(StaffAccountRepository accounts, PasswordHasher passwordHasher,
			StaffAuditTrail audit, Clock clock) {
		this.accounts = accounts;
		this.passwordHasher = passwordHasher;
		this.audit = audit;
		this.clock = clock;
	}

	@Transactional
	public StaffAccount create(String username, String rawPassword, Long actorId, String clientIp) {
		StaffUsername normalized = StaffUsername.of(username);
		passwordPolicy.check(normalized.value(), rawPassword);
		StaffAccount actor = requireActor(actorId);
		StaffAccount saved = accounts.save(StaffAccount.withHashedPassword(normalized.value(),
				passwordHasher.hash(rawPassword), Instant.now(clock)));
		audit.record(StaffAuditEventType.ACCOUNT_CREATED, actor, saved.id(), saved.username(), clientIp);
		return saved;
	}

	@Transactional(readOnly = true)
	public List<StaffAccount> list() {
		return accounts.findAll();
	}

	/**
	 * 部分更新：enabled 与 password 都可缺省；expectedVersion 必填（由 HTTP 层检查）。
	 * 冲突时先读回当前行，响应因此能给出对方版本号与最后修改人。
	 */
	@Transactional
	public StaffAccount update(Long id, long expectedVersion, Boolean enabled, String rawPassword, Long actorId,
			String clientIp) {
		StaffAccount current = accounts.findById(id)
				.orElseThrow(() -> new BusinessException(StaffErrorCode.STAFF_ACCOUNT_NOT_FOUND));
		if (enabled == null && rawPassword == null) {
			throw BusinessException.invalidField(StaffErrorCode.INVALID_STAFF_ACCOUNT,
					"request", "NO_CHANGE_REQUESTED");
		}
		if (rawPassword != null) {
			passwordPolicy.check(current.username(), rawPassword);
		}
		StaffAccount actor = requireActor(actorId);
		StaffAccount candidate = current;
		if (enabled != null) {
			candidate = enabled ? candidate.enable(actorId) : candidate.disable(actorId);
		}
		if (rawPassword != null) {
			candidate = candidate.resetPassword(passwordHasher.hash(rawPassword), actorId);
		}
		StaffAccount saved = accounts.update(candidate, expectedVersion).orElseThrow(() -> conflictOf(id));
		if (enabled != null && enabled != current.enabled()) {
			audit.record(enabled ? StaffAuditEventType.ACCOUNT_ENABLED : StaffAuditEventType.ACCOUNT_DISABLED,
					actor, saved.id(), saved.username(), clientIp);
		}
		if (rawPassword != null) {
			audit.record(StaffAuditEventType.PASSWORD_RESET, actor, saved.id(), saved.username(), clientIp);
		}
		return saved;
	}

	private BusinessException conflictOf(Long id) {
		StaffAccount current = accounts.findById(id)
				.orElseThrow(() -> new BusinessException(StaffErrorCode.STAFF_ACCOUNT_NOT_FOUND));
		String lastModifiedBy = current.lastModifiedBy() == null ? null
				: accounts.findById(current.lastModifiedBy()).map(StaffAccount::username).orElse(null);
		return new BusinessException(StaffErrorCode.STAFF_ACCOUNT_VERSION_CONFLICT,
				current.version(), lastModifiedBy);
	}

	private StaffAccount requireActor(Long actorId) {
		return accounts.findById(actorId)
				.orElseThrow(() -> new IllegalStateException("the authenticated staff account disappeared"));
	}
}
