package dev.microkernel.core;

import dev.microkernel.api.GreetingExtension;
import org.junit.jupiter.api.Test;
import org.pf4j.PluginWrapper;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PluginRuntimeExtensionDrainTest {
	public static volatile CountDownLatch started;
	public static volatile CountDownLatch release;
	public static volatile AtomicBoolean contextClosed;

	@Test
	void waitsForExtensionInvocationBeforeClosingPluginContext() throws Exception {
		Path directory = Files.createTempDirectory("plugin-extension-drain-test");
		Path archive = directory.resolve("extension-drain-1.0.0.jar");
		writePlugin(archive);
		started = new CountDownLatch(1);
		release = new CountDownLatch(1);
		contextClosed = new AtomicBoolean();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.refresh();
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			ExecutorService executor = Executors.newFixedThreadPool(2);
			try {
				runtime.installPlugin(archive);
				GreetingExtension extension = runtime.greetingExtensions().getFirst();
				Future<String> invocation = executor.submit(() -> runtime.invokeExtension(extension,
						GreetingExtension::greet));
				assertTrue(started.await(2, TimeUnit.SECONDS));

				Future<PluginInfo> stop = executor.submit(() -> runtime.stopPlugin("extension-drain"));
				assertFalse(stop.isDone());
				assertFalse(contextClosed.get());

				release.countDown();
				assertEquals("finished", invocation.get(2, TimeUnit.SECONDS));
				assertEquals("DISABLED", stop.get(2, TimeUnit.SECONDS).state());
				assertTrue(contextClosed.get());
			} finally {
				release.countDown();
				executor.shutdownNow();
				runtime.close();
			}
		}
	}

	@Test
	void restoresExtensionInvocationAfterDrainTimeout() throws Exception {
		Path directory = Files.createTempDirectory("plugin-extension-timeout-test");
		Path archive = directory.resolve("extension-drain-1.0.0.jar");
		writePlugin(archive);
		started = new CountDownLatch(1);
		release = new CountDownLatch(1);
		contextClosed = new AtomicBoolean();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.refresh();
			PluginRuntime runtime = new PluginRuntime(directory, parent, java.time.Duration.ofMillis(50));
			ExecutorService executor = Executors.newSingleThreadExecutor();
			try {
				runtime.installPlugin(archive);
				GreetingExtension extension = runtime.greetingExtensions().getFirst();
				Future<String> invocation = executor.submit(() -> runtime.invokeExtension(extension,
						GreetingExtension::greet));
				assertTrue(started.await(2, TimeUnit.SECONDS));

				assertThrows(RuntimeException.class, () -> runtime.stopPlugin("extension-drain"));
				assertFalse(contextClosed.get());
				assertEquals("FAILED", runtime.plugin("extension-drain").orElseThrow().state());
				assertFalse(runtime.unloadPlugin("extension-drain"));

				release.countDown();
				assertEquals("finished", invocation.get(2, TimeUnit.SECONDS));

				started = new CountDownLatch(1);
				release = new CountDownLatch(1);
				Future<String> restored = executor.submit(() -> runtime.invokeExtension(
						runtime.greetingExtensions().getFirst(), GreetingExtension::greet));
				assertTrue(started.await(2, TimeUnit.SECONDS));
				release.countDown();
				assertEquals("finished", restored.get(2, TimeUnit.SECONDS));
				assertEquals("plugin-asset", new String(runtime.readPluginAsset(
						"extension-drain", "1.0.0", "sample.txt").orElseThrow(),
						java.nio.charset.StandardCharsets.UTF_8));

				runtime.stopPlugin("extension-drain");
				assertTrue(contextClosed.get());
			} finally {
				release.countDown();
				executor.shutdownNow();
				runtime.close();
			}
		}
	}

	private void writePlugin(Path archive) throws Exception {
		Manifest manifest = new Manifest();
		Attributes attributes = manifest.getMainAttributes();
		attributes.putValue("Manifest-Version", "1.0");
		attributes.putValue("Plugin-Id", "extension-drain");
		attributes.putValue("Plugin-Version", "1.0.0");
		attributes.putValue("Plugin-Class", ExtensionDrainPlugin.class.getName());
		attributes.putValue("Plugin-Requires", ">=0.1.0");
		try (JarOutputStream output = new JarOutputStream(Files.newOutputStream(archive), manifest)) {
			for (Class<?> type : List.of(ExtensionDrainPlugin.class, BlockingGreetingExtension.class)) {
				String name = type.getName().replace('.', '/') + ".class";
				output.putNextEntry(new JarEntry(name));
				try (InputStream input = type.getClassLoader().getResourceAsStream(name)) {
					input.transferTo(output);
				}
				output.closeEntry();
			}
			output.putNextEntry(new JarEntry("assets/sample.txt"));
			output.write("plugin-asset".getBytes(java.nio.charset.StandardCharsets.UTF_8));
			output.closeEntry();
			output.putNextEntry(new JarEntry("META-INF/extensions.idx"));
			output.write((BlockingGreetingExtension.class.getName() + "\n")
					.getBytes(java.nio.charset.StandardCharsets.UTF_8));
			output.closeEntry();
		}
	}

	public static final class ExtensionDrainPlugin extends dev.microkernel.api.PlatformPlugin {
		public ExtensionDrainPlugin(PluginWrapper wrapper) {
			super(wrapper);
		}
	}

	@Component
	@org.pf4j.Extension
	public static final class BlockingGreetingExtension implements GreetingExtension,
			org.springframework.beans.factory.DisposableBean {

		public BlockingGreetingExtension() {
		}

		@Override
		public void destroy() {
			contextClosed.set(true);
		}

		@Override
		public String greet() {
			started.countDown();
			try {
				release.await();
				return "finished";
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException(exception);
			}
		}
	}
}
