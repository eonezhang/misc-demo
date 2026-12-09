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
		AtomicInteger restorations = new AtomicInteger();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.registerBean(PluginContributionHandler.class, () -> new PluginContributionHandler() {
				@Override
				public int order() {
					return 0;
				}

				@Override
				public PluginContribution apply(String pluginId,
						org.springframework.context.ConfigurableApplicationContext pluginContext) {
					return new PluginContribution() {
						@Override
						public void restore() {
							restorations.incrementAndGet();
						}

						@Override
						public void revoke() {
							revocations.incrementAndGet();
							if (failRevocation.get()) {
								throw new IllegalStateException("Injected revocation failure");
							}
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
				assertEquals(1, restorations.get());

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

	@Test
	void restoresContributionsAfterRevocationFailureAndRetriesWithoutReapplying() throws Exception {
		Path directory = Files.createTempDirectory("plugin-restoration-test");
		Path archive = directory.resolve("revocation-test-1.0.0.jar");
		writePlugin(archive);
		AtomicBoolean failRevocation = new AtomicBoolean(true);
		AtomicInteger applies = new AtomicInteger();
		AtomicInteger activations = new AtomicInteger();
		AtomicInteger restorations = new AtomicInteger();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.registerBean(PluginContributionHandler.class, () -> new PluginContributionHandler() {
				@Override
				public int order() {
					return 50;
				}

				@Override
				public PluginContribution apply(String pluginId,
						org.springframework.context.ConfigurableApplicationContext pluginContext) {
					applies.incrementAndGet();
					return new PluginContribution() {
						@Override
						public void activate() {
							activations.incrementAndGet();
						}

						@Override
						public void restore() {
							restorations.incrementAndGet();
						}

						@Override
						public void revoke() {
							if (failRevocation.get()) {
								throw new IllegalStateException("Injected revocation failure");
							}
						}
					};
				}
			});
			parent.refresh();
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			try {
				runtime.installPlugin(archive);
				assertThrows(RuntimeException.class, () -> runtime.stopPlugin("revocation-test"));
				assertEquals(1, restorations.get());

				failRevocation.set(false);
				assertEquals("DISABLED", runtime.stopPlugin("revocation-test").state());
				assertEquals(1, applies.get());
				assertEquals(1, activations.get());
			} finally {
				runtime.close();
			}
		}
	}

	@Test
	void doesNotDiscardPluginWhenStartupCompensationCannotComplete() throws Exception {
		Path directory = Files.createTempDirectory("plugin-startup-revocation-test");
		Path archive = directory.resolve("revocation-test-1.0.0.jar");
		writePlugin(archive);
		AtomicBoolean failCleanup = new AtomicBoolean(true);
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.registerBean(PluginContributionHandler.class, () -> new PluginContributionHandler() {
				@Override
				public int order() {
					return 0;
				}

				@Override
				public PluginContribution apply(String pluginId,
						org.springframework.context.ConfigurableApplicationContext pluginContext) {
					return new PluginContribution() {
						@Override
						public void activate() {
							throw new IllegalStateException("Injected activation failure");
						}

						@Override
						public void completeRevoke() {
							if (failCleanup.get()) {
								throw new IllegalStateException("Injected cleanup failure");
							}
						}

						@Override
						public void revoke() {
						}
					};
				}
			});
			parent.refresh();
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			try {
				assertThrows(PluginRevocationException.class, () -> runtime.installPlugin(archive));
				assertFalse(runtime.unloadPlugin("revocation-test"));
				assertTrue(Files.exists(archive));

				failCleanup.set(false);
				assertEquals("DISABLED", runtime.stopPlugin("revocation-test").state());
			} finally {
				runtime.close();
			}
		}
	}

	@Test
	void restoresAfterFinalCleanupFailureAndClosesOnRetry() throws Exception {
		Path directory = Files.createTempDirectory("plugin-cleanup-retry-test");
		Path archive = directory.resolve("revocation-test-1.0.0.jar");
		writePlugin(archive);
		AtomicBoolean failCleanup = new AtomicBoolean(true);
		AtomicInteger restorations = new AtomicInteger();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.registerBean(PluginContributionHandler.class, () -> new PluginContributionHandler() {
				@Override
				public int order() {
					return 0;
				}

				@Override
				public PluginContribution apply(String pluginId,
						org.springframework.context.ConfigurableApplicationContext pluginContext) {
					return new PluginContribution() {
						@Override
						public void restore() {
							restorations.incrementAndGet();
						}

						@Override
						public void completeRevoke() {
							if (failCleanup.get()) {
								throw new IllegalStateException("Injected cleanup failure");
							}
						}

						@Override
						public void revoke() {
						}
					};
				}
			});
			parent.refresh();
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			try {
				runtime.installPlugin(archive);
				assertThrows(PluginRevocationException.class, () -> runtime.stopPlugin("revocation-test"));
				assertEquals(1, restorations.get());
				assertFalse(runtime.unloadPlugin("revocation-test"));
				failCleanup.set(false);
				assertEquals("DISABLED", runtime.stopPlugin("revocation-test").state());
				assertTrue(runtime.unloadPlugin("revocation-test"));
			} finally {
				runtime.close();
			}
		}
	}

	@Test
	void doesNotRestoreNeverActivatedContributionsDuringCleanupRetry() throws Exception {
		Path directory = Files.createTempDirectory("plugin-never-activated-test");
		Path archive = directory.resolve("revocation-test-1.0.0.jar");
		writePlugin(archive);
		AtomicBoolean failRevocation = new AtomicBoolean(true);
		AtomicInteger restorations = new AtomicInteger();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.registerBean(PluginContributionHandler.class, () -> new PluginContributionHandler() {
				@Override
				public int order() {
					return 0;
				}

				@Override
				public PluginContribution apply(String pluginId,
						org.springframework.context.ConfigurableApplicationContext pluginContext) {
					return new PluginContribution() {
						@Override
						public void activate() {
							throw new IllegalStateException("Injected activation failure");
						}

						@Override
						public void restore() {
							restorations.incrementAndGet();
						}

						@Override
						public void revoke() {
							if (failRevocation.get()) {
								throw new IllegalStateException("Injected revocation failure");
							}
						}
					};
				}
			});
			parent.refresh();
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			try {
				assertThrows(PluginRevocationException.class, () -> runtime.installPlugin(archive));
				failRevocation.set(false);
				assertEquals("DISABLED", runtime.stopPlugin("revocation-test").state());
				assertEquals(0, restorations.get());
				assertTrue(runtime.unloadPlugin("revocation-test"));
			} finally {
				runtime.close();
			}
		}
	}

	@Test
	void doesNotFinalizeContributionsWhenStartupRevocationFails() throws Exception {
		Path directory = Files.createTempDirectory("plugin-incomplete-startup-test");
		Path archive = directory.resolve("revocation-test-1.0.0.jar");
		writePlugin(archive);
		AtomicBoolean failRevocation = new AtomicBoolean(true);
		AtomicInteger finalCleanups = new AtomicInteger();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.registerBean(PluginContributionHandler.class, () -> new PluginContributionHandler() {
				@Override
				public int order() {
					return 0;
				}

				@Override
				public PluginContribution apply(String pluginId,
						org.springframework.context.ConfigurableApplicationContext pluginContext) {
					return new PluginContribution() {
						@Override
						public void activate() {
							throw new IllegalStateException("Injected activation failure");
						}

						@Override
						public void revoke() {
							if (failRevocation.get()) {
								throw new IllegalStateException("Injected revocation failure");
							}
						}

						@Override
						public void completeRevoke() {
							finalCleanups.incrementAndGet();
						}
					};
				}
			});
			parent.refresh();
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			try {
				assertThrows(PluginRevocationException.class, () -> runtime.installPlugin(archive));
				assertEquals(0, finalCleanups.get());
				assertFalse(runtime.unloadPlugin("revocation-test"));
				failRevocation.set(false);
				assertEquals("DISABLED", runtime.stopPlugin("revocation-test").state());
				assertEquals(1, finalCleanups.get());
				assertTrue(runtime.unloadPlugin("revocation-test"));
			} finally {
				runtime.close();
			}
		}
	}

	@Test
	void doesNotRestoreCompletedContributionWhenLaterCleanupFails() throws Exception {
		Path directory = Files.createTempDirectory("plugin-partial-cleanup-test");
		Path archive = directory.resolve("revocation-test-1.0.0.jar");
		writePlugin(archive);
		AtomicBoolean failCleanup = new AtomicBoolean(true);
		AtomicInteger completedRestores = new AtomicInteger();
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.registerBean("completed", PluginContributionHandler.class, () -> handler(10,
					new PluginContribution() {
						@Override
						public void restore() {
							completedRestores.incrementAndGet();
						}

						@Override
						public void revoke() {
						}
					}));
			parent.registerBean("failing", PluginContributionHandler.class, () -> handler(0,
					new PluginContribution() {
						@Override
						public void completeRevoke() {
							if (failCleanup.get()) {
								throw new IllegalStateException("Injected cleanup failure");
							}
						}

						@Override
						public void revoke() {
						}
					}));
			parent.refresh();
			PluginRuntime runtime = new PluginRuntime(directory, parent);
			try {
				runtime.installPlugin(archive);
				assertThrows(PluginRevocationException.class, () -> runtime.stopPlugin("revocation-test"));
				assertEquals(0, completedRestores.get());
				assertFalse(runtime.unloadPlugin("revocation-test"));
				failCleanup.set(false);
				assertEquals("DISABLED", runtime.stopPlugin("revocation-test").state());
				assertTrue(runtime.unloadPlugin("revocation-test"));
			} finally {
				runtime.close();
			}
		}
	}

	private PluginContributionHandler handler(int order, PluginContribution contribution) {
		return new PluginContributionHandler() {
			@Override
			public int order() {
				return order;
			}

			@Override
			public PluginContribution apply(String pluginId,
					org.springframework.context.ConfigurableApplicationContext pluginContext) {
				return contribution;
			}
		};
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
