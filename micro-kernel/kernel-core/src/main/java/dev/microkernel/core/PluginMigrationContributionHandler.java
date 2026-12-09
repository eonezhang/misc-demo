package dev.microkernel.core;

import dev.microkernel.api.PluginMigrationProvider;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ConfigurableApplicationContext;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;

public final class PluginMigrationContributionHandler implements PluginContributionHandler {
	private static final Logger logger = LoggerFactory.getLogger(PluginMigrationContributionHandler.class);
	private static final Pattern PLUGIN_ID_PATTERN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{0,63}");
	private final ObjectProvider<DataSource> dataSources;

	public PluginMigrationContributionHandler(ObjectProvider<DataSource> dataSources) {
		this.dataSources = dataSources;
	}

	@Override
	public int order() {
		return 10;
	}

	@Override
	public PluginContribution apply(String pluginId, ConfigurableApplicationContext pluginContext) {
		List<String> locations = pluginContext.getBeansOfType(PluginMigrationProvider.class).values().stream()
				.flatMap(provider -> provider.locations().stream())
				.toList();
		if (locations.isEmpty()) {
			logger.info("Plugin '{}' declares no database migrations", pluginId);
			return () -> { };
		}
		if (locations.stream().anyMatch(location -> !location.startsWith("classpath:") || location.contains(".."))) {
			throw new IllegalArgumentException("Plugin migration locations must stay on the plugin classpath");
		}
		if (!PLUGIN_ID_PATTERN.matcher(pluginId).matches()) {
			throw new IllegalArgumentException("Invalid plugin id for database schema: " + pluginId);
		}
		DataSource dataSource = dataSources.getIfAvailable();
		if (dataSource == null) {
			throw new IllegalStateException("Plugin '" + pluginId + "' declares migrations but no DataSource is configured");
		}
		String schema = schemaName(pluginId);
		int migrationsExecuted;
		try {
			Flyway flyway = Flyway.configure(pluginContext.getClassLoader())
					.dataSource(dataSource)
					.schemas(schema)
					.defaultSchema(schema)
					.table("flyway_schema_history")
					.locations(locations.toArray(String[]::new))
					.load();
			try {
				migrationsExecuted = flyway.migrate().migrationsExecuted;
			} catch (RuntimeException exception) {
				throw new PluginMigrationCommittedException(pluginId, exception);
			}
		} catch (PluginMigrationCommittedException exception) {
			throw exception;
		}
		logger.info("Applied {} database migrations for plugin '{}' in schema '{}'", migrationsExecuted, pluginId,
				schema);
		return new PluginContribution() {
			@Override
			public boolean hasCommittedChanges() {
				return true;
			}

			@Override
			public void revoke() {
			}
		};
	}

	public static String schemaName(String pluginId) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(pluginId.getBytes(StandardCharsets.UTF_8));
			return "plg_" + HexFormat.of().formatHex(digest, 0, 20);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is not available", exception);
		}
	}
}