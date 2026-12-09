package cn.tripcrm.cms.server.common.security;

import cn.tripcrm.cms.server.staff.domain.LoginAttemptPort;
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
	public boolean isLocked(String username) {
		return Boolean.TRUE.equals(redis.hasKey(lockKey(username)));
	}

	@Override
	public int recordFailure(String username, Duration window) {
		String key = failureKey(username);
		Long count = redis.opsForValue().increment(key);
		if (count != null && count == 1L) {
			redis.expire(key, window);
		}
		return count == null ? 1 : count.intValue();
	}

	@Override
	public void lock(String username, Duration duration) {
		redis.opsForValue().set(lockKey(username), "locked", duration);
	}

	@Override
	public void clear(String username) {
		redis.delete(failureKey(username));
		redis.delete(lockKey(username));
	}

	private static String failureKey(String username) {
		return FAILURE_PREFIX + username;
	}

	private static String lockKey(String username) {
		return LOCK_PREFIX + username;
	}
}
