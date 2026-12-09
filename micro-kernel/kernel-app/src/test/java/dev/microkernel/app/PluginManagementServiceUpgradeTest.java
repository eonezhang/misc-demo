package dev.microkernel.app;

import dev.microkernel.core.PlatformEventBus;
import dev.microkernel.core.PluginContribution;
import dev.microkernel.core.PluginContributionHandler;
import dev.microkernel.core.PluginEventContributionHandler;
import dev.microkernel.core.PluginInfo;
import dev.microkernel.core.PluginJobContributionHandler;
import dev.microkernel.core.PluginJobScheduler;
import dev.microkernel.core.PluginMigrationContributionHandler;
import dev.microkernel.core.PluginPermissionContributionHandler;
import dev.microkernel.core.PluginPermissionRegistry;
import dev.microkernel.core.PluginRuntime;
import dev.microkernel.core.PluginUiContributionHandler;
import dev.microkernel.core.PluginUiRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;
import org.springframework.mock.web.MockMultipartFile;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginManagementServiceUpgradeTest {
	@ParameterizedTest
	@CsvSource({ "false,false", "true,false", "true,true" })
	void doesNotRestoreOldCodeAfterMigrationHasCommitted(boolean failDuringActivation,
			boolean failDuringRevocation) throws IOException {
		Path directory = Files.createTempDirectory("plugin-upgrade-test");
		DataSource dataSource = dataSource(directory);
		PluginJobScheduler jobScheduler = new PluginJobScheduler();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			FailingContributionHandler failure = contributions(parent, dataSource, jobScheduler);
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			PluginManagementService service = managementService(runtime, dataSource, directory);
			try {
				Path oldArchive = directory.resolve("upgrade-test-1.0.0.jar");
				writePlugin(oldArchive, "1.0.0", List.of("V1__create_upgrade_record.sql"));
				assertEquals("1.0.0", runtime.installPlugin(oldArchive).version());

				failure.fail = true;
				failure.failDuringActivation = failDuringActivation;
				failure.failDuringRevocation = failDuringRevocation;
				Path newArchive = directory.resolve("upgrade-test-2.0.0.jar");
				Path upload = Files.createTempFile(directory, "upload-", ".jar");
				writePlugin(upload, "2.0.0", List.of("V1__create_upgrade_record.sql",
						"V2__add_upgrade_marker.sql"));
				IllegalStateException exception = assertThrows(IllegalStateException.class,
						() -> service.upgrade("upgrade-test", new MockMultipartFile("archive", Files.readAllBytes(upload)),
								"tester"));
				assertTrue(exception.getMessage().contains("forward fix"),
						() -> "actual=" + exception + ", cause=" + exception.getCause()
								+ ", suppressed=" + java.util.Arrays.toString(exception.getSuppressed()));
				assertEquals(failDuringActivation ? 1 : 0, failure.revocations);

				PluginInfo current = runtime.plugin("upgrade-test").orElseThrow();
				assertEquals("2.0.0", current.version());
				assertEquals("FAILED", current.state());
				assertTrue(Files.exists(newArchive));
				assertTrue(Files.list(directory.resolve(".backups")).findAny().isPresent());
				assertEquals(1, new JdbcTemplate(dataSource).queryForObject(
						"SELECT COUNT(*) FROM information_schema.columns WHERE LOWER(table_name) = 'upgrade_record' "
								+ "AND LOWER(column_name) = 'upgrade_marker'", Integer.class));
			} finally {
				runtime.close();
			}
		} finally {
			jobScheduler.close();
		}
	}

	@Test
	void retainsNewArchiveWhenRollbackCannotUnloadFailedPlugin() throws IOException {
		Path directory = Files.createTempDirectory("plugin-rollback-test");
		DataSource dataSource = dataSource(directory);
		PluginJobScheduler jobScheduler = new PluginJobScheduler();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			FailingContributionHandler failure = contributions(parent, dataSource, jobScheduler);
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			PluginManagementService service = managementService(runtime, dataSource, directory);
			try {
				Path oldArchive = directory.resolve("upgrade-test-1.0.0.jar");
				writePlugin(oldArchive, "1.0.0", List.of("V1__create_upgrade_record.sql"), false, true);
				runtime.installPlugin(oldArchive);

				failure.fail = true;
				failure.failDuringActivation = true;
				failure.failDuringRevocation = true;
				failure.failVersion = "2.0.0";
				Path newArchive = directory.resolve("upgrade-test-2.0.0.jar");
				Path upload = Files.createTempFile(directory, "upload-", ".jar");
				writePlugin(upload, "2.0.0", List.of("V1__create_upgrade_record.sql",
						"V2__add_upgrade_marker.sql"), false, true);
				IllegalStateException exception = assertThrows(IllegalStateException.class,
						() -> service.upgrade("upgrade-test", new MockMultipartFile("archive", Files.readAllBytes(upload)),
								"tester"));

				assertTrue(exception.getMessage().contains("rollback aborted"),
						() -> "actual=" + exception + ", cause=" + exception.getCause() + ", runtime=" + runtime.plugins());
				assertTrue(Files.exists(newArchive));
				assertFalse(Files.exists(oldArchive));
				assertTrue(Files.list(directory.resolve(".backups")).findAny().isPresent());
				assertEquals("2.0.0", runtime.plugin("upgrade-test").orElseThrow().version());
				assertEquals("FAILED", runtime.plugin("upgrade-test").orElseThrow().state());
				assertEquals(1, runtime.plugins().size());
				failure.failDuringRevocation = false;
				assertEquals("DISABLED", service.stop("upgrade-test", "tester").state());
				service.uninstall("upgrade-test", "tester");
				assertTrue(runtime.plugin("upgrade-test").isEmpty());
				assertFalse(Files.exists(newArchive));
				assertFalse(Files.exists(oldArchive));
				assertTrue(Files.list(directory.resolve(".backups")).findAny().isPresent());
			} finally {
				failure.failDuringRevocation = false;
				runtime.close();
			}
		} finally {
			jobScheduler.close();
		}
	}

	@Test
	void restoresOldVersionWhenNewPluginCanBeUnloaded() throws IOException {
		Path directory = Files.createTempDirectory("plugin-rollback-success-test");
		DataSource dataSource = dataSource(directory);
		PluginJobScheduler jobScheduler = new PluginJobScheduler();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			FailingContributionHandler failure = contributions(parent, dataSource, jobScheduler);
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			PluginManagementService service = managementService(runtime, dataSource, directory);
			try {
				Path oldArchive = directory.resolve("upgrade-test-1.0.0.jar");
				writePlugin(oldArchive, "1.0.0", List.of("V1__create_upgrade_record.sql"), false, true);
				runtime.installPlugin(oldArchive);
				failure.fail = true;
				failure.failDuringActivation = true;
				failure.failVersion = "2.0.0";
				Path newArchive = directory.resolve("upgrade-test-2.0.0.jar");
				Path upload = Files.createTempFile(directory, "upload-", ".jar");
				writePlugin(upload, "2.0.0", List.of("V1__create_upgrade_record.sql",
						"V2__add_upgrade_marker.sql"), false, true);

				assertThrows(IllegalStateException.class, () -> service.upgrade("upgrade-test",
						new MockMultipartFile("archive", Files.readAllBytes(upload)), "tester"));

				assertFalse(Files.exists(newArchive));
				assertTrue(Files.exists(oldArchive));
				assertEquals("1.0.0", runtime.plugin("upgrade-test").orElseThrow().version());
				assertEquals("STARTED", runtime.plugin("upgrade-test").orElseThrow().state());
				assertEquals(1, runtime.plugins().size());
			} finally {
				runtime.close();
			}
		} finally {
			jobScheduler.close();
		}
	}

	private DataSource dataSource(Path directory) {
		return new SimpleDriverDataSource(new org.h2.Driver(),
				"jdbc:h2:mem:" + directory.getFileName() + ";DB_CLOSE_DELAY=-1", "sa", "");
	}

	private FailingContributionHandler contributions(AnnotationConfigApplicationContext parent, DataSource dataSource,
			PluginJobScheduler jobScheduler) {
		parent.registerBean(DataSource.class, () -> dataSource);
		parent.registerBean(PlatformEventBus.class);
		parent.registerBean(PluginJobScheduler.class, () -> jobScheduler);
		parent.registerBean(PluginPermissionRegistry.class);
		parent.registerBean(PluginUiRegistry.class);
		parent.registerBean(PluginMigrationContributionHandler.class);
		parent.registerBean(PluginPermissionContributionHandler.class);
		parent.registerBean(PluginEventContributionHandler.class);
		parent.registerBean(PluginJobContributionHandler.class);
		parent.registerBean(PluginUiContributionHandler.class);
		FailingContributionHandler failure = new FailingContributionHandler();
		parent.registerBean(FailingContributionHandler.class, () -> failure);
		parent.refresh();
		return failure;
	}

	private PluginManagementService managementService(PluginRuntime runtime, DataSource dataSource, Path directory) {
		StandardEnvironment environment = new StandardEnvironment();
		environment.getPropertySources().addFirst(new MapPropertySource("test",
				Map.of("platform.plugins.directory", directory.toString())));
		try (AnnotationConfigApplicationContext resources = new AnnotationConfigApplicationContext()) {
			resources.registerBean(DataSource.class, () -> dataSource);
			resources.refresh();
			PluginAuditLog auditLog = new PluginAuditLog(resources.getBeanProvider(DataSource.class), resources);
			PluginMetrics metrics = new PluginMetrics(new SimpleMeterRegistry(), runtime);
			return new PluginManagementService(runtime, auditLog, metrics, environment);
		}
	}

	private void writePlugin(Path path, String version, List<String> migrations) throws IOException {
		writePlugin(path, version, migrations, true, false);
	}

	private void writePlugin(Path path, String version, List<String> migrations, boolean withConfiguration,
			boolean rollbackPlugin) throws IOException {
		Manifest manifest = new Manifest();
		Attributes attributes = manifest.getMainAttributes();
		attributes.putValue("Manifest-Version", "1.0");
		attributes.putValue("Plugin-Id", "upgrade-test");
		attributes.putValue("Plugin-Version", version);
		attributes.putValue("Plugin-Class", rollbackPlugin
				? dev.microkernel.rollbackplugin.RollbackTestPlugin.class.getName()
				: "dev.microkernel.testplugin.UpgradeTestPlugin");
		attributes.putValue("Plugin-Requires", ">=0.1.0");
		try (JarOutputStream output = new JarOutputStream(Files.newOutputStream(path), manifest)) {
			List<Class<?>> types = rollbackPlugin
					? List.of(dev.microkernel.rollbackplugin.RollbackTestPlugin.class)
					: withConfiguration
					? List.of(dev.microkernel.testplugin.UpgradeTestPlugin.class,
							dev.microkernel.testplugin.UpgradeTestConfiguration.class)
					: List.of(dev.microkernel.testplugin.UpgradeTestPlugin.class);
			for (Class<?> type : types) {
				String name = type.getName().replace('.', '/') + ".class";
				output.putNextEntry(new JarEntry(name));
				try (InputStream input = type.getClassLoader().getResourceAsStream(name)) {
					input.transferTo(output);
				}
				output.closeEntry();
			}
			for (String migration : migrations) {
				output.putNextEntry(new JarEntry("db/upgrade-test/" + migration));
				try (InputStream input = getClass().getClassLoader()
						.getResourceAsStream("db/upgrade-test/" + migration)) {
					input.transferTo(output);
				}
				output.closeEntry();
			}
		}
	}

	private static final class FailingContributionHandler implements PluginContributionHandler {
		private volatile boolean fail;
		private volatile boolean failDuringActivation;
		private volatile boolean failDuringRevocation;
		private volatile String failVersion;
		private volatile int revocations;

		@Override
		public int order() {
			return 150;
		}

		@Override
		public PluginContribution apply(String pluginId, ConfigurableApplicationContext pluginContext) {
			if (!fail || (failVersion != null && !failVersion.equals(
					pluginContext.getBean(org.springframework.core.env.Environment.class)
							.getProperty("plugin.version")))) {
				return () -> { };
			}
			if (!failDuringActivation) {
				throw new IllegalStateException("Injected failure after migration");
			}
			return new PluginContribution() {
				@Override
				public void activate() {
					throw new IllegalStateException("Injected activation failure after migration");
				}

				@Override
				public void revoke() {
					revocations++;
					if (failDuringRevocation) {
						throw new IllegalStateException("Injected revocation failure after migration");
					}
				}
			};
		}
	}
}
