package cn.tripcrm.cms.server.interfaces.rest.staff.dto;

/** 建号只收登录名与初始密码；平台角色不通过 HTTP 授予。 */
public record CreateStaffAccountRequest(String username, String password) {
}
