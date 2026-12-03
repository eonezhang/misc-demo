package dev.microkernel.app;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

@Component
public final class PluginAuditLog {
	private static final int CAPACITY = 1000;
	private final ConcurrentLinkedDeque<PluginAuditEntry> entries = new ConcurrentLinkedDeque<>();
	private final JdbcClient jdbcClient;

	public PluginAuditLog(ObjectProvider<DataSource> dataSources, ResourceLoader resourceLoader) {
		DataSource dataSource = dataSources.getIfAvailable();
		if (dataSource == null) {
			jdbcClient = null;
			return;
		}
		Flyway.configure(resourceLoader.getClassLoader())
				.dataSource(dataSource)
				.schemas("platform")
				.defaultSchema("platform")
				.table("flyway_schema_history")
				.locations("classpath:db/platform-migration")
				.load()
				.migrate();
		jdbcClient = JdbcClient.create(dataSource);
	}

	public void record(String actor, String operation, String pluginId, String version, String outcome) {
		Instant time = Instant.now();
		if (jdbcClient != null) {
			jdbcClient.sql("insert into \"platform\".plugin_audit (created_at, actor, operation, plugin_id, version, outcome) "
					+ "values (:createdAt, :actor, :operation, :pluginId, :version, :outcome)")
				.param("createdAt", java.sql.Timestamp.from(time))
				.param("actor", actor)
				.param("operation", operation)
				.param("pluginId", pluginId)
				.param("version", version)
				.param("outcome", outcome)
				.update();
		}
		entries.addFirst(new PluginAuditEntry(time, actor, operation, pluginId, version, outcome));
		while (entries.size() > CAPACITY) {
			entries.pollLast();
		}
	}

	public List<PluginAuditEntry> recent(int limit) {
		if (jdbcClient != null) {
			return jdbcClient.sql("select created_at, actor, operation, plugin_id, version, outcome "
					+ "from \"platform\".plugin_audit order by id desc limit :limit")
				.param("limit", Math.clamp(limit, 1, CAPACITY))
				.query((resultSet, rowNumber) -> new PluginAuditEntry(resultSet.getTimestamp("created_at").toInstant(),
						resultSet.getString("actor"), resultSet.getString("operation"),
						resultSet.getString("plugin_id"), resultSet.getString("version"),
						resultSet.getString("outcome")))
				.list();
		}
		return entries.stream().limit(Math.clamp(limit, 1, CAPACITY)).toList();
	}
}