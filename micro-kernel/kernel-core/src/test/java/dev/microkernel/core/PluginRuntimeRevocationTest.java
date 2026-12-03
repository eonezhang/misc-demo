package dev.microkernel.core;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginRuntimeRevocationTest {
	@Test
	void retainsFailedPluginUntilRevocationCanBeRetried() throws Exception {
		Path directory = Files.createTempDirectory("plugin-revocation-test");
		Path archive = directory.resolve("revocation-test-1.0.0.jar");
		writePlugin(archive);
		AtomicBoolean failRevocation = new AtomicBoolean(true);
		AtomicInteger revocations = new AtomicInteger();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.registerBean(PluginContributionHandler.class, () -> new PluginContributionHandler() {
				@Override
				public int order() {
					return 0;
				}

				@Override
				public PluginContribution apply(String pluginId,
						org.springframework.context.ConfigurableApplicationContext pluginContext) {
					return () -> {
						revocations.incrementAndGet();
						if (failRevocation.get()) {
							throw new IllegalStateException("Injected revocation failure");
						}
					};
				}
			});
			parent.refresh();
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			try {
				runtime.installPlugin(archive);
				assertThrows(RuntimeException.class, () -> runtime.stopPlugin("revocation-test"));
				assertFalse(runtime.unloadPlugin("revocation-test"));
				assertTrue(Files.exists(archive));
				assertEquals("FAILED", runtime.plugin("revocation-test").orElseThrow().state());

				failRevocation.set(false);
				assertEquals("DISABLED", runtime.stopPlugin("revocation-test").state());
				assertEquals(2, revocations.get());
				assertTrue(runtime.unloadPlugin("revocation-test"));
				assertTrue(runtime.plugin("revocation-test").isEmpty());
			} finally {
				runtime.close();
			}
		}
	}

	private void writePlugin(Path archive) throws Exception {
		Manifest manifest = new Manifest();
		Attributes attributes = manifest.getMainAttributes();
		attributes.putValue("Manifest-Version", "1.0");
		attributes.putValue("Plugin-Id", "revocation-test");
		attributes.putValue("Plugin-Version", "1.0.0");
		attributes.putValue("Plugin-Class", RevocationTestPlugin.class.getName());
		attributes.putValue("Plugin-Requires", ">=0.1.0");
		try (JarOutputStream output = new JarOutputStream(Files.newOutputStream(archive), manifest)) {
			String name = RevocationTestPlugin.class.getName().replace('.', '/') + ".class";
			output.putNextEntry(new JarEntry(name));
			try (InputStream input = RevocationTestPlugin.class.getClassLoader().getResourceAsStream(name)) {
				input.transferTo(output);
			}
			output.closeEntry();
		}
	}
}
