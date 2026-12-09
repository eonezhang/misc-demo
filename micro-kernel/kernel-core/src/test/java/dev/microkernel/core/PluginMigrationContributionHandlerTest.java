package dev.microkernel.core;

import dev.microkernel.api.PluginMigrationProvider;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;

import javax.sql.DataSource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PluginMigrationContributionHandlerTest {
	@Test
	void isolatesPluginIdsThatPreviouslySharedASchema() {
		DataSource dataSource = dataSource();
		migrate(dataSource, "orders-api", "db/migration-test/orders-api");
		migrate(dataSource, "orders_api", "db/migration-test/orders_api");

		List<String> schemas = new JdbcTemplate(dataSource).queryForList(
				"SELECT DISTINCT table_schema FROM information_schema.tables "
						+ "WHERE LOWER(table_name) = 'flyway_schema_history'",
				String.class);
		assertEquals(2, schemas.size());
	}

	@Test
	void treatsFlywayFailureAsCommitStateUnknown() {
		DataSource dataSource = new org.springframework.jdbc.datasource.SimpleDriverDataSource(new org.h2.Driver(),
				"jdbc:h2:mem:migration-failure", "sa", "");
		try (var context = new org.springframework.context.annotation.AnnotationConfigApplicationContext()) {
			context.registerBean(DataSource.class, () -> dataSource);
			context.registerBean(PluginMigrationProvider.class,
					() -> () -> java.util.List.of("classpath:db/migration-failure"));
			context.refresh();
			PluginMigrationContributionHandler handler = new PluginMigrationContributionHandler(
					context.getBeanProvider(DataSource.class));

			assertThrows(PluginMigrationCommittedException.class, () -> handler.apply("migration-test", context));
		}
	}

	private void migrate(DataSource dataSource, String pluginId, String location) {
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext();
				AnnotationConfigApplicationContext plugin = new AnnotationConfigApplicationContext()) {
			parent.registerBean(DataSource.class, () -> dataSource);
			parent.refresh();
			plugin.registerBean(PluginMigrationProvider.class, () -> () -> List.of("classpath:" + location));
			plugin.refresh();
			new PluginMigrationContributionHandler(parent.getBeanProvider(DataSource.class)).apply(pluginId, plugin);
		}
	}

	private DataSource dataSource() {
		return new SimpleDriverDataSource(new org.h2.Driver(),
				"jdbc:h2:mem:plugin-schema-isolation;DB_CLOSE_DELAY=-1", "sa", "");
	}
}
