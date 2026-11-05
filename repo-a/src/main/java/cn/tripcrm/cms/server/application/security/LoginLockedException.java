package cn.tripcrm.cms.server.application.security;

/** 该用户名 + 客户端 IP 正处于临时锁定窗口，提示与密码错误可区分。 */
public class LoginLockedException extends RuntimeException {

	public LoginLockedException() {
		super("too many failed logins; the username and client are temporarily locked");
	}
}
