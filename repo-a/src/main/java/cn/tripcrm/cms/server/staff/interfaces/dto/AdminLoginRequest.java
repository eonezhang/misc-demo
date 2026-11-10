package cn.tripcrm.cms.server.staff.interfaces.dto;

/** 后台登录请求体：JSON，不是 form-urlencoded。 */
public record AdminLoginRequest(String username, String password) {
}
