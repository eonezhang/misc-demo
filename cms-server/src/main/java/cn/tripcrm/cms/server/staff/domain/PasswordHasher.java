package cn.tripcrm.cms.server.staff.domain;

/** 出站端口：明文只在这里存在过一次，出去的是不可逆的散列。 */
public interface PasswordHasher {

	String hash(String rawPassword);
}
