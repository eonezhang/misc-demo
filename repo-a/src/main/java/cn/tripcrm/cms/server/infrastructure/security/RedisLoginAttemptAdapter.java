package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.domain.staff.LoginAttemptPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Redis 实现：失败计数与锁定是两个键，成功登录时一起清掉。 */
@Component
public class RedisLoginAttemptAdapter implements LoginAttemptPort {

	private static final String FAILURE_PREFIX = "cms:login:failures:";
	private static final String LOCK_PREFIX = "cms:login:lock:";

	private final StringRedisTemplate redis;

	public RedisLoginAttemptAdapter(StringRedisTemplate redis) {
		this.redis = redis;
	}

	@Override
	public boolean isLocked(String username, String clientIp) {
		return Boolean.TRUE.equals(redis.hasKey(lockKey(username, clientIp)));
	}

	@Override
	public int recordFailure(String username, String clientIp, Duration window) {
		String key = failureKey(username, clientIp);
		Long count = redis.opsForValue().increment(key);
		if (count != null && count == 1L) {
			redis.expire(key, window);
		}
		return count == null ? 1 : count.intValue();
	}

	@Override
	public void lock(String username, String clientIp, Duration duration) {
		redis.opsForValue().set(lockKey(username, clientIp), "locked", duration);
	}

	@Override
	public void clear(String username, String clientIp) {
		redis.delete(failureKey(username, clientIp));
		redis.delete(lockKey(username, clientIp));
	}

	private static String failureKey(String username, String clientIp) {
		return FAILURE_PREFIX + username + ":" + clientIp;
	}

	private static String lockKey(String username, String clientIp) {
		return LOCK_PREFIX + username + ":" + clientIp;
	}
}
