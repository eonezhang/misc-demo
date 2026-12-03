package dev.microkernel.plugins.greeting;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
final class GreetingDataStore {
	private final JdbcClient jdbcClient;
	private final String schema;

	GreetingDataStore(JdbcClient jdbcClient, @Value("${platform.plugin.schema}") String schema) {
		this.jdbcClient = jdbcClient;
		this.schema = schema;
	}

	int count() {
		return jdbcClient.sql("select count(*) from \"" + schema + "\".greeting_record")
				.query(Integer.class)
				.single();
	}
}