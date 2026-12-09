package dev.microkernel.core;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Health and actuator probes read plugin state on a request thread. They must never block behind
 * a lifecycle operation that is waiting for work to drain, and must never traverse PF4J's plain
 * HashMap registries while a lifecycle change mutates them.
 */
class PluginRuntimeSnapshotTest {
	@Test
	void readsDoNotBlockWhileStopIsWaitingToDrain() throws Exception {
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.refresh();
			// No plugins directory content, so the stop path stalls only on the blocked extension call.
			PluginRuntime runtime = new PluginRuntime(Path.of("build", "missing-plugins"),
					parent, java.time.Duration.ofSeconds(30));
			ExecutorService executor = Executors.newFixedThreadPool(2);
			try {
				runtime.start();
				assertTrue(runtime.plugins().isEmpty());

				// Hold the runtime lock the same way a real stop does, then read from another thread.
				CountDownLatch locked = new CountDownLatch(1);
				CountDownLatch release = new CountDownLatch(1);
				Future<?> stop = executor.submit(() -> {
					synchronized (runtime) {
						locked.countDown();
						release.await();
					}
					return null;
				});
				assertTrue(locked.await(2, TimeUnit.SECONDS));

				Future<List<PluginInfo>> probe = executor.submit(runtime::plugins);
				assertEquals(List.of(), probe.get(2, TimeUnit.SECONDS));

				release.countDown();
				stop.get(2, TimeUnit.SECONDS);
			} finally {
				executor.shutdownNow();
			}
		}
	}

	@Test
	void snapshotTracksStateAcrossLifecycleChanges() throws Exception {
		try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
			parent.refresh();
			PluginRuntime runtime = new PluginRuntime(Path.of("build", "missing-plugins"), parent);
			try {
				assertTrue(runtime.plugin("absent").isEmpty());
				runtime.start();
				assertTrue(runtime.plugin("absent").isEmpty());
				assertEquals(List.of(), runtime.plugins());
			} finally {
				runtime.close();
			}
			assertFalse(runtime.plugin("absent").isPresent());
			assertEquals(List.of(), runtime.plugins());
		}
	}
}