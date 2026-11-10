package cn.tripcrm.cms.server.staff.interfaces.dto;

/** 建号只收登录名与初始密码；平台角色不通过 HTTP 授予。 */
public record CreateStaffAccountRequest(String username, String password) {
}
