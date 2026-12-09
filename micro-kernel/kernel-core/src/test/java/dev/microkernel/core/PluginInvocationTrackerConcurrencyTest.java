package dev.microkernel.core;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginInvocationTrackerConcurrencyTest {
	private static final String PLUGIN_ID = "concurrent-plugin";

	@Test
	void keepsLeaseBalanceWhenAcquireAndReleaseRunConcurrently() throws Exception {
		PluginInvocationTracker tracker = new PluginInvocationTracker(Duration.ofSeconds(5));
		tracker.register(PLUGIN_ID);
		tracker.activate(PLUGIN_ID);

		int threads = 8;
		int iterations = 2000;
		ExecutorService executor = Executors.newFixedThreadPool(threads);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<?>> futures = new ArrayList<>();
		try {
			for (int thread = 0; thread < threads; thread++) {
				futures.add(executor.submit(() -> {
					start.await();
					for (int iteration = 0; iteration < iterations; iteration++) {
						try (PluginInvocationTracker.Lease ignored = tracker.acquire(PLUGIN_ID)) {
							Thread.onSpinWait();
						}
					}
					return null;
				}));
			}
			start.countDown();
			for (Future<?> future : futures) {
				future.get(30, TimeUnit.SECONDS);
			}
		} finally {
			executor.shutdownNow();
		}

		// Lost lease updates would leave the counter above zero and time this drain out.
		assertDoesNotThrow(() -> tracker.drain(PLUGIN_ID));
		assertFalse(tracker.isActive(PLUGIN_ID));
	}

	@Test
	void rejectsNewLeasesWhileDrainingThenCompletesAfterLeaseRelease() throws Exception {
		PluginInvocationTracker tracker = new PluginInvocationTracker(Duration.ofSeconds(5));
		tracker.register(PLUGIN_ID);
		tracker.activate(PLUGIN_ID);
		assertTrue(tracker.isActive(PLUGIN_ID));

		PluginInvocationTracker.Lease lease = tracker.acquire(PLUGIN_ID);
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			Future<?> drain = executor.submit(() -> {
				tracker.drain(PLUGIN_ID);
				return null;
			});
			// A held lease keeps drain blocked, so the entry must already be closed.
			awaitDraining(tracker);
			lease.close();
			drain.get(5, TimeUnit.SECONDS);
		} finally {
			lease.close();
			executor.shutdownNow();
		}

		assertFalse(tracker.isActive(PLUGIN_ID));

		// Restoring the same generation reopens the entry and allows a later stop.
		tracker.restore(PLUGIN_ID);
		assertTrue(tracker.isActive(PLUGIN_ID));
		try (PluginInvocationTracker.Lease reopened = tracker.acquire(PLUGIN_ID)) {
			assertTrue(tracker.isActive(PLUGIN_ID));
		}
		assertDoesNotThrow(() -> tracker.drain(PLUGIN_ID));
		assertFalse(tracker.isActive(PLUGIN_ID));
	}

	private static void awaitDraining(PluginInvocationTracker tracker) throws InterruptedException {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
		while (System.nanoTime() < deadline) {
			try {
				tracker.acquire(PLUGIN_ID).close();
			} catch (IllegalStateException draining) {
				return;
			}
			Thread.sleep(5);
		}
		throw new AssertionError("Tracker never started draining");
	}
}