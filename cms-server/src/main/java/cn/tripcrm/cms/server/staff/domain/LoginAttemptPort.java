package cn.tripcrm.cms.server.staff.domain;

import java.time.Duration;

/**
 * 出站端口：登录失败计数与锁定。计数只按用户名分桶（代理后客户端 IP 不可信且会共享），
 * 存 Redis，多实例共享同一份判定；窗口与锁定时长由应用层决定。
 */
public interface LoginAttemptPort {

	boolean isLocked(String username);

	int recordFailure(String username, Duration window);

	void lock(String username, Duration duration);

	void clear(String username);
}
