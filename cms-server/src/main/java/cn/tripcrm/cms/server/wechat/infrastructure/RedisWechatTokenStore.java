package cn.tripcrm.cms.server.wechat.infrastructure;

import cn.tripcrm.cms.server.wechat.application.config.WechatProperties;
import cn.tripcrm.cms.server.wechat.application.port.WechatTokenPort;
import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import cn.tripcrm.cms.server.wechat.domain.port.WechatGateway;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Redis 共享 token 缓存 + 单飞刷新；锁竞争失败者短暂等待后读缓存，而不是一起打微信。 */
@Component
public class RedisWechatTokenStore implements WechatTokenPort {

	private static final Duration LOCK_TTL = Duration.ofSeconds(10);
	private static final int WAIT_ATTEMPTS = 40;
	private static final long WAIT_MILLIS = 50L;

	private final StringRedisTemplate redis;
	private final WechatGateway gateway;
	private final WechatProperties properties;

	public RedisWechatTokenStore(StringRedisTemplate redis, WechatGateway gateway,
			WechatProperties properties) {
		this.redis = redis;
		this.gateway = gateway;
		this.properties = properties;
	}

	@Override
	public String token(WechatCredential credential) {
		String key = key(credential);
		String cached = redis.opsForValue().get(key);
		if (hasText(cached)) {
			return cached;
		}
		String lockKey = key + ":lock";
		Boolean acquired = redis.opsForValue().setIfAbsent(lockKey, "1", LOCK_TTL);
		if (Boolean.TRUE.equals(acquired)) {
			try {
				return refreshAndCache(credential, key);
			} finally {
				redis.delete(lockKey);
			}
		}
		for (int attempt = 0; attempt < WAIT_ATTEMPTS; attempt++) {
			String value = redis.opsForValue().get(key);
			if (hasText(value)) {
				return value;
			}
			try {
				Thread.sleep(WAIT_MILLIS);
			} catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
				break;
			}
		}
		return refreshAndCache(credential, key);
	}

	@Override
	public void invalidate(WechatCredential credential) {
		redis.delete(key(credential));
	}

	private String refreshAndCache(WechatCredential credential, String key) {
		String token = gateway.accessToken(credential);
		redis.opsForValue().set(key, token, properties.tokenTtl());
		return token;
	}

	private static String key(WechatCredential credential) {
		return "cms:wechat:token:" + credential.appId();
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
