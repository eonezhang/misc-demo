package dev.microkernel.core;

import dev.microkernel.api.GreetingExtension;
import org.junit.jupiter.api.Test;
import org.pf4j.PluginWrapper;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A stopping plugin still looks alive to callers: its routes are registered and its context is
 * open until the final cleanup. Extension admission must therefore stay open until every
 * contribution has finished draining, otherwise the requests being drained fail on their own
 * extension call and surface as server errors.
 */
class PluginStopOrderingTest {
	@Test
	void keepsExtensionAdmissionOpenWhileContributionsDrain() throws Exception {
		CountDownLatch revokeStarted = new CountDownLatch(1);
		CountDownLatch allowRevokeToFinish = new CountDownLatch(1);
		PluginContribution contribution = new PluginContribution() {
			@Override
			public void revoke() {
				revokeStarted.countDown();
				awaitQuietly(allowRevokeToFinish);
			}
		};

		try (Fixtures fixtures = new Fixtures(contribution)) {
			Future<PluginInfo> stop = fixtures.executor.submit(() -> fixtures.runtime.stopPlugin(fixtures.pluginId));
			assertTrue(revokeStarted.await(2, TimeUnit.SECONDS));

			// Mid-drain: routes and context are still live, so an in-flight request calling an
			// extension must still succeed instead of getting "not accepting extension invocations".
			assertEquals("served", fixtures.greet());

			allowRevokeToFinish.countDown();
			assertEquals("DISABLED", stop.get(5, TimeUnit.SECONDS).state());
		} finally {
			allowRevokeToFinish.countDown();
		}
	}

	@Test
	void reopensBothAdmissionGatesWhenRevokeFails() throws Exception {
		CountDownLatch revokeStarted = new CountDownLatch(1);
		CountDownLatch allowRevokeToFinish = new CountDownLatch(1);
		PluginContribution contribution = new PluginContribution() {
			@Override
			public void revoke() {
				revokeStarted.countDown();
				awaitQuietly(allowRevokeToFinish);
				throw new IllegalStateException("Injected revocation failure");
			}
		};

		try (Fixtures fixtures = new Fixtures(contribution)) {
			Future<PluginInfo> stop = fixtures.executor.submit(() -> fixtures.runtime.stopPlugin(fixtures.pluginId));
			assertTrue(revokeStarted.await(2, TimeUnit.SECONDS));
			allowRevokeToFinish.countDown();

			// A failed stop must leave a plugin that serves requests *and* extensions, never one that
			// answers REST but rejects every extension call.
			assertThrows(ExecutionException.class, () -> stop.get(5, TimeUnit.SECONDS));
			// PF4J reports a failed stop as FAILED, but the plugin is retained and keeps serving.
			assertEquals("FAILED", fixtures.runtime.plugin(fixtures.pluginId).orElseThrow().state());
			assertEquals("served", fixtures.greet());
		} finally {
			allowRevokeToFinish.countDown();
		}
	}

	@Test
	void reopensBothAdmissionGatesWhenFinalCleanupFails() throws Exception {
		CountDownLatch revokeStarted = new CountDownLatch(1);
		CountDownLatch allowRevokeToFinish = new CountDownLatch(1);
		PluginContribution contribution = new PluginContribution() {
			@Override
			public void revoke() {
				revokeStarted.countDown();
				awaitQuietly(allowRevokeToFinish);
			}

			@Override
			public void completeRevoke() {
				throw new IllegalStateException("Injected cleanup failure");
			}
		};

		try (Fixtures fixtures = new Fixtures(contribution)) {
			Future<PluginInfo> stop = fixtures.executor.submit(() -> fixtures.runtime.stopPlugin(fixtures.pluginId));
			assertTrue(revokeStarted.await(2, TimeUnit.SECONDS));
			allowRevokeToFinish.countDown();

			// Cleanup runs last, after extension admission was already closed, so this is the path
			// where forgetting to reopen the tracker turns a retryable stop into a broken plugin.
			assertThrows(ExecutionException.class, () -> stop.get(5, TimeUnit.SECONDS));
			assertEquals("served", fixtures.greet());
		} finally {
			allowRevokeToFinish.countDown();
		}
	}

	private static void awaitQuietly(CountDownLatch latch) {
		try {
			latch.await(5, TimeUnit.SECONDS);
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	/** Builds one installed plugin whose only contribution acts as the drain barrier. */
	private static final class Fixtures implements AutoCloseable {
		private final AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext();
		private final ExecutorService executor = Executors.newSingleThreadExecutor();
		private final PluginRuntime runtime;
		private final String pluginId = "stop-ordering";

		private Fixtures(PluginContribution contribution) throws Exception {
			Path directory = Files.createTempDirectory(pluginId + "-test");
			Path archive = writePlugin(directory);
			parent.registerBean(PluginContributionHandler.class, () -> new PluginContributionHandler() {
				@Override
				public int order() {
					return 0;
				}

				@Override
				public PluginContribution apply(String ignored, org.springframework.context.ConfigurableApplicationContext pluginContext) {
					return contribution;
				}
			});
			parent.refresh();
			runtime = new PluginRuntime(directory, parent);
			runtime.installPlugin(archive);
		}

		private String greet() {
			GreetingExtension extension = runtime.greetingExtensions().getFirst();
			return runtime.invokeExtension(extension, GreetingExtension::greet);
		}

		@Override
		public void close() {
			executor.shutdownNow();
			runtime.close();
			parent.close();
		}

		private static Path writePlugin(Path directory) throws Exception {
			Path archive = directory.resolve("stop-ordering-1.0.0.jar");
			Manifest manifest = new Manifest();
			Attributes attributes = manifest.getMainAttributes();
			attributes.putValue("Manifest-Version", "1.0");
			attributes.putValue("Plugin-Id", "stop-ordering");
			attributes.putValue("Plugin-Version", "1.0.0");
			attributes.putValue("Plugin-Class", OrderingPlugin.class.getName());
			attributes.putValue("Plugin-Requires", ">=0.1.0");
			try (JarOutputStream output = new JarOutputStream(Files.newOutputStream(archive), manifest)) {
				for (Class<?> type : List.of(OrderingPlugin.class, ServingGreetingExtension.class)) {
					String name = type.getName().replace('.', '/') + ".class";
					output.putNextEntry(new JarEntry(name));
					try (InputStream input = type.getClassLoader().getResourceAsStream(name)) {
						input.transferTo(output);
					}
					output.closeEntry();
				}
				output.putNextEntry(new JarEntry("META-INF/extensions.idx"));
				output.write((ServingGreetingExtension.class.getName() + "\n").getBytes(StandardCharsets.UTF_8));
				output.closeEntry();
			}
			return archive;
		}
	}

	public static final class OrderingPlugin extends dev.microkernel.api.PlatformPlugin {
		public OrderingPlugin(PluginWrapper wrapper) {
			super(wrapper);
		}
	}

	@Component
	@org.pf4j.Extension
	public static final class ServingGreetingExtension implements GreetingExtension {
		@Override
		public String greet() {
			return "served";
		}
	}
}