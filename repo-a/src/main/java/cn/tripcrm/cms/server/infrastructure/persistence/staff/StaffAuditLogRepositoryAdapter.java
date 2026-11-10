package cn.tripcrm.cms.server.infrastructure.persistence.staff;

import cn.tripcrm.cms.server.domain.staff.StaffAuditLog;
import cn.tripcrm.cms.server.domain.staff.StaffAuditLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class StaffAuditLogRepositoryAdapter implements StaffAuditLogRepository {

	private final StaffAuditLogJpaRepository delegate;

	public StaffAuditLogRepositoryAdapter(StaffAuditLogJpaRepository delegate) {
		this.delegate = delegate;
	}

	@Override
	public StaffAuditLog append(StaffAuditLog log) {
		return delegate.saveAndFlush(StaffAuditLogEntity.from(log)).toDomain();
	}

	@Override
	public List<StaffAuditLog> findPage(int page, int size) {
		return delegate.findAll(PageRequest.of(page, size,
					Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"))))
				.getContent().stream().map(StaffAuditLogEntity::toDomain).toList();
	}

	@Override
	public long count() {
		return delegate.count();
	}
}
