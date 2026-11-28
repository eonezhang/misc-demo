package cn.tripcrm.cms.server.staff.infrastructure.persistence;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAuditLog;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class)
public interface StaffPersistenceMapper {

	StaffAccountEntity toEntity(StaffAccount account);

	@Mapping(target = "disable", ignore = true)
	@Mapping(target = "enable", ignore = true)
	StaffAccount toDomain(StaffAccountEntity entity);

	StaffAuditLogEntity toEntity(StaffAuditLog log);

	StaffAuditLog toDomain(StaffAuditLogEntity entity);
}
