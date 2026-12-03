package dev.microkernel.core;

import dev.microkernel.api.PluginJob;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginJobSchedulerRevocationTest {
	@Test
	void retainsRunningJobAfterRevocationTimeout() throws Exception {
		CountDownLatch started = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		PluginJobScheduler scheduler = new PluginJobScheduler(Duration.ofMillis(100));
		try {
			Runnable revoke = scheduler.schedule("blocking-plugin", new PluginJob() {
				@Override
				public String id() {
					return "blocking";
				}

				@Override
				public Duration interval() {
					return Duration.ofDays(1);
				}

				@Override
				public void execute() {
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
			});
			assertTrue(started.await(2, TimeUnit.SECONDS));
			assertTimeoutPreemptively(Duration.ofSeconds(2), () -> assertThrows(IllegalStateException.class, revoke::run));
			assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
				release.countDown();
				revoke.run();
			});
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
			scheduler.schedule("blocking-plugin", new PluginJob() {
				@Override
				public String id() {
					return "blocking-close";
				}

				@Override
				public Duration interval() {
					return Duration.ofDays(1);
				}

				@Override
				public void execute() {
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
			});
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
}
