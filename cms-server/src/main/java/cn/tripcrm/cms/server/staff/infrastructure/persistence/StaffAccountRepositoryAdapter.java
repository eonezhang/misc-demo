package cn.tripcrm.cms.server.staff.infrastructure.persistence;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.staff.domain.PlatformRole;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.staff.domain.StaffErrorCode;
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
	private final StaffPersistenceMapper mapper;

	public StaffAccountRepositoryAdapter(StaffAccountJpaRepository delegate, StaffPersistenceMapper mapper) {
		this.delegate = delegate;
		this.mapper = mapper;
	}

	@Override
	public boolean existsWithPlatformRole(PlatformRole role) {
		return delegate.existsByPlatformRole(role);
	}

	@Override
	public Optional<StaffAccount> findByUsername(String username) {
		return delegate.findByUsername(username).map(mapper::toDomain);
	}

	@Override
	public Optional<StaffAccount> findById(Long id) {
		return delegate.findById(id).map(mapper::toDomain);
	}

	@Override
	public List<StaffAccount> findAllById(List<Long> ids) {
		return delegate.findAllById(ids).stream().map(mapper::toDomain).toList();
	}

	@Override
	public List<StaffAccount> findAll() {
		return delegate.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
				.map(mapper::toDomain).toList();
	}

	/**
	 * 用户名的全局唯一由库裁定：并发下后插入者拿到约束冲突，在这里翻译成领域冲突回 409。
	 * 只翻译用户名唯一约束；其它完整性错误原样上抛，绝不误报成"用户名已存在"。
	 */
	@Override
	public StaffAccount save(StaffAccount account) {
		try {
			return mapper.toDomain(delegate.saveAndFlush(mapper.toEntity(account)));
		} catch (DataIntegrityViolationException violation) {
			if (account.id() == null && isUsernameConflict(violation)) {
				throw new BusinessException(StaffErrorCode.STAFF_USERNAME_CONFLICT);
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
		return delegate.findById(account.id()).map(mapper::toDomain);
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
