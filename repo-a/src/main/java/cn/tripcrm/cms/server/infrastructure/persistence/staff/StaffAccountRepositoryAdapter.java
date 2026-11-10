package cn.tripcrm.cms.server.infrastructure.persistence.staff;

import cn.tripcrm.cms.server.domain.staff.PlatformRole;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import cn.tripcrm.cms.server.domain.staff.StaffUsernameAlreadyExistsException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class StaffAccountRepositoryAdapter implements StaffAccountRepository {

	/** 与 V1__create_staff_account.sql 的约束名一致；只有它才代表用户名重复。 */
	private static final String USERNAME_UNIQUE_CONSTRAINT = "uq_staff_account_username";

	private final StaffAccountJpaRepository delegate;

	public StaffAccountRepositoryAdapter(StaffAccountJpaRepository delegate) {
		this.delegate = delegate;
	}

	@Override
	public boolean existsWithPlatformRole(PlatformRole role) {
		return delegate.existsByPlatformRole(role);
	}

	@Override
	public Optional<StaffAccount> findByUsername(String username) {
		return delegate.findByUsername(username).map(StaffAccountEntity::toDomain);
	}

	@Override
	public Optional<StaffAccount> findById(Long id) {
		return delegate.findById(id).map(StaffAccountEntity::toDomain);
	}

	@Override
	public List<StaffAccount> findAllById(List<Long> ids) {
		return delegate.findAllById(ids).stream().map(StaffAccountEntity::toDomain).toList();
	}

	@Override
	public List<StaffAccount> findAll() {
		return delegate.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
				.map(StaffAccountEntity::toDomain).toList();
	}

	/**
	 * 用户名的全局唯一由库裁定：并发下后插入者拿到约束冲突，在这里翻译成领域冲突回 409。
	 * 只翻译用户名唯一约束；其它完整性错误原样上抛，绝不误报成"用户名已存在"。
	 */
	@Override
	public StaffAccount save(StaffAccount account) {
		try {
			return delegate.saveAndFlush(StaffAccountEntity.from(account)).toDomain();
		} catch (DataIntegrityViolationException violation) {
			if (account.id() == null && isUsernameConflict(violation)) {
				throw new StaffUsernameAlreadyExistsException(account.username());
			}
			throw violation;
		}
	}

	@Override
	public Optional<StaffAccount> update(StaffAccount account, long expectedVersion) {
		int updated = delegate.updateAccount(account.id(), account.passwordHash(), account.enabled(),
				account.lastModifiedBy(), expectedVersion);
		if (updated == 0) {
			return Optional.empty();
		}
		return delegate.findById(account.id()).map(StaffAccountEntity::toDomain);
	}

	private static boolean isUsernameConflict(DataIntegrityViolationException violation) {
		for (Throwable cause = violation; cause != null; cause = cause.getCause()) {
			String message = cause.getMessage();
			if (message != null && message.contains(USERNAME_UNIQUE_CONSTRAINT)) {
				return true;
			}
		}
		return false;
	}
}
