package dev.microkernel.core;

import dev.microkernel.api.PluginJob;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginJobSchedulerRevocationTest {
	@Test
	void restoresRunningJobAfterRevocationTimeout() throws Exception {
		CountDownLatch started = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		AtomicInteger executions = new AtomicInteger();
		PluginJobScheduler scheduler = new PluginJobScheduler(Duration.ofMillis(100));
		try {
			var registration = scheduler.schedule("blocking-plugin", blockingJob(started, release, executions));
			assertTrue(started.await(2, TimeUnit.SECONDS));
			assertTimeoutPreemptively(Duration.ofSeconds(2),
					() -> assertThrows(IllegalStateException.class, registration::pause));

			release.countDown();
			registration.resume();
			assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
				while (executions.get() < 2) {
					Thread.sleep(10);
				}
			});
			assertEquals(2, executions.get());

			registration.pause();
			registration.close();
		} finally {
			release.countDown();
			scheduler.close();
		}
	}

	@Test
	void retainsRunningJobAfterSchedulerCloseTimeout() throws Exception {
		CountDownLatch started = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		PluginJobScheduler scheduler = new PluginJobScheduler(Duration.ofMillis(100));
		try {
			scheduler.schedule("blocking-plugin", blockingJob(started, release, new AtomicInteger()));
			assertTrue(started.await(2, TimeUnit.SECONDS));
			assertTimeoutPreemptively(Duration.ofSeconds(2),
					() -> assertThrows(IllegalStateException.class, scheduler::close));
			assertTimeoutPreemptively(Duration.ofSeconds(2),
					() -> assertThrows(IllegalStateException.class, scheduler::close));
		} finally {
			release.countDown();
			scheduler.close();
		}
	}

	private PluginJob blockingJob(CountDownLatch started, CountDownLatch release, AtomicInteger executions) {
		return new PluginJob() {
			@Override
			public String id() {
				return "blocking";
			}

			@Override
			public Duration interval() {
				return Duration.ofMillis(10);
			}

			@Override
			public void execute() {
				if (executions.incrementAndGet() > 1) {
					return;
				}
				started.countDown();
				boolean interrupted = false;
				while (true) {
					try {
						release.await();
						break;
					} catch (InterruptedException exception) {
						interrupted = true;
					}
				}
				if (interrupted) {
					Thread.currentThread().interrupt();
				}
			}
		};
	}
}
