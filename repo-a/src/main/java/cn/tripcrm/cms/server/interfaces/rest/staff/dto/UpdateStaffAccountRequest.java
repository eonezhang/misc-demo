package cn.tripcrm.cms.server.interfaces.rest.staff.dto;

/** 部分更新：expectedVersion 必填，enabled 与 password 至少给一个。 */
public record UpdateStaffAccountRequest(Long expectedVersion, Boolean enabled, String password) {
}
