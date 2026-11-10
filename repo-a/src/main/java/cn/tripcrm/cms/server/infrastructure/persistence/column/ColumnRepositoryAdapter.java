package cn.tripcrm.cms.server.infrastructure.persistence.column;

import cn.tripcrm.cms.server.domain.column.Column;
import cn.tripcrm.cms.server.domain.column.ColumnCodeAlreadyExistsException;
import cn.tripcrm.cms.server.domain.column.ColumnRepository;
import cn.tripcrm.cms.server.domain.column.ColumnVersionConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ColumnRepositoryAdapter implements ColumnRepository {

	/** 与 V6__create_site_column.sql 的约束名一致；只有它才代表站点内标识重复。 */
	private static final String COLUMN_CODE_UNIQUE_CONSTRAINT = "uq_site_column_code";

	private final ColumnJpaRepository delegate;

	public ColumnRepositoryAdapter(ColumnJpaRepository delegate) {
		this.delegate = delegate;
	}

	@Override
	public Optional<Column> findInSite(Long siteId, Long columnId) {
		return delegate.findBySiteIdAndId(siteId, columnId).map(ColumnEntity::toDomain);
	}

	@Override
	public Optional<Column> findByCode(Long siteId, String code) {
		return delegate.findBySiteIdAndColumnCode(siteId, code).map(ColumnEntity::toDomain);
	}

	@Override
	public List<Column> findAllBySite(Long siteId) {
		return delegate.findAllBySiteIdOrderBySortOrderAscIdAsc(siteId).stream()
				.map(ColumnEntity::toDomain)
				.toList();
	}

	/**
	 * 唯一性只由库的唯一约束裁定：并发下后插入者会拿到约束冲突，在这里翻译成领域冲突，
	 * 由上层统一回 409。saveAndFlush 让约束在事务提交前、即在这里触发，并顺带带回生成的 id，
	 * 不需要插入后再回读一次。
	 */
	@Override
	public Column insert(Column column) {
		try {
			return delegate.saveAndFlush(ColumnEntity.from(column)).toDomain();
		} catch (DataIntegrityViolationException violation) {
			if (isCodeConflict(violation)) {
				throw new ColumnCodeAlreadyExistsException(column.code());
			}
			throw violation;
		}
	}

	@Override
	public void revise(Column revised, long expectedVersion) {
		try {
			int updated = delegate.revise(revised.siteId(), revised.id(), revised.code(), revised.name(),
					revised.sortOrder(), revised.enabled(), revised.version(), revised.updatedBy(),
					revised.updatedAt(), expectedVersion);
			if (updated == 0) {
				throw conflict(revised.siteId(), revised.id(), expectedVersion);
			}
		} catch (DataIntegrityViolationException violation) {
			// 条件更新通过了版本关、却在唯一约束上落败：并发把标识改成了同一个值。
			if (isCodeConflict(violation)) {
				throw new ColumnCodeAlreadyExistsException(revised.code());
			}
			throw violation;
		}
	}

	@Override
	public boolean hasArticles(Long siteId, Long columnId) {
		return delegate.hasArticles(siteId, columnId);
	}

	@Override
	public boolean delete(Long siteId, Long columnId) {
		return delegate.deleteIfChildless(siteId, columnId) > 0;
	}

	private ColumnVersionConflictException conflict(Long siteId, Long columnId, long expectedVersion) {
		return delegate.findBySiteIdAndId(siteId, columnId)
				.map(current -> new ColumnVersionConflictException(expectedVersion, current.version(),
						current.updatedBy()))
				.orElseGet(() -> new ColumnVersionConflictException(expectedVersion, 0, null));
	}

	private static boolean isCodeConflict(DataIntegrityViolationException violation) {
		for (Throwable cause = violation; cause != null; cause = cause.getCause()) {
			String message = cause.getMessage();
			if (message != null && message.contains(COLUMN_CODE_UNIQUE_CONSTRAINT)) {
				return true;
			}
		}
		return false;
	}
}
