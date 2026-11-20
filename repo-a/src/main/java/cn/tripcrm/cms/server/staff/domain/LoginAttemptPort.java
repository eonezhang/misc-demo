package cn.tripcrm.cms.server.staff.domain;

import java.time.Duration;

/**
 * 出站端口：登录失败计数与锁定。计数按"用户名 + 客户端 IP"分桶，存 Redis，
 * 多实例共享同一份判定；窗口与锁定时长由应用层决定。
 */
public interface LoginAttemptPort {

	boolean isLocked(String username, String clientIp);

	int recordFailure(String username, String clientIp, Duration window);

	void lock(String username, String clientIp, Duration duration);

	void clear(String username, String clientIp);
}
