package cn.tripcrm.cms.server.staff.interfaces;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.site.interfaces.SiteWebMapper;
import cn.tripcrm.cms.server.staff.application.StaffAuditLogView;
import cn.tripcrm.cms.server.staff.application.StaffIdentity;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.interfaces.dto.StaffAccountResponse;
import cn.tripcrm.cms.server.staff.interfaces.dto.StaffAuditLogResponse;
import cn.tripcrm.cms.server.staff.interfaces.dto.StaffIdentityResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class, uses = SiteWebMapper.class)
public interface StaffWebMapper {

	@Mapping(target = "staffAccountId", source = "id")
	StaffAccountResponse toAccountResponse(StaffAccount account);

	StaffAuditLogResponse toAuditLogResponse(StaffAuditLogView view);

	@Mapping(target = "staffAccountId", source = "account.id")
	@Mapping(target = "username", source = "account.username")
	@Mapping(target = "platformRole", source = "account.platformRole")
	@Mapping(target = "permissions", expression = "java(identity.account().permissionCodes())")
	@Mapping(target = "sites", source = "sites")
	StaffIdentityResponse toIdentityResponse(StaffIdentity identity);
}
