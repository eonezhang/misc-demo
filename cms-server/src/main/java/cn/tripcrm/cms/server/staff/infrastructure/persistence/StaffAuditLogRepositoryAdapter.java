package cn.tripcrm.cms.server.staff.infrastructure.persistence;

import cn.tripcrm.cms.server.staff.domain.StaffAuditLog;
import cn.tripcrm.cms.server.staff.domain.StaffAuditLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class StaffAuditLogRepositoryAdapter implements StaffAuditLogRepository {

	private final StaffAuditLogJpaRepository delegate;
	private final StaffPersistenceMapper mapper;

	public StaffAuditLogRepositoryAdapter(StaffAuditLogJpaRepository delegate, StaffPersistenceMapper mapper) {
		this.delegate = delegate;
		this.mapper = mapper;
	}

	@Override
	public StaffAuditLog append(StaffAuditLog log) {
		return mapper.toDomain(delegate.saveAndFlush(mapper.toEntity(log)));
	}

	@Override
	public List<StaffAuditLog> findPage(int page, int size) {
		return delegate.findAll(PageRequest.of(page, size,
					Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"))))
				.getContent().stream().map(mapper::toDomain).toList();
	}

	@Override
	public long count() {
		return delegate.count();
	}
}
