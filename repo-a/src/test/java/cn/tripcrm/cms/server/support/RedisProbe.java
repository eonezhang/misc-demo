package cn.tripcrm.cms.server.support;

import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;

import java.util.List;

/** Reads the Redis side of the deployment so tests can assert session storage as an observable effect. */
final class RedisProbe {

	private static RedisClient client;
	private static StatefulRedisConnection<String, String> connection;

	private RedisProbe() {
	}

	private static synchronized StatefulRedisConnection<String, String> connection(String host, int port) {
		if (connection == null) {
			client = RedisClient.create("redis://" + host + ":" + port);
			connection = client.connect();
		}
		return connection;
	}

	static List<String> keys(String host, int port, String pattern) {
		return connection(host, port).sync().keys(pattern);
	}

	static long ttl(String host, int port, String key) {
		return connection(host, port).sync().ttl(key);
	}
}
