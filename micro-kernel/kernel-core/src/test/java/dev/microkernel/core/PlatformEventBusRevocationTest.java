package dev.microkernel.core;

import dev.microkernel.api.PlatformEvent;
import dev.microkernel.api.PlatformEventListener;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformEventBusRevocationTest {
	@Test
	void retainsRunningListenerAfterRevocationTimeout() throws Exception {
		CountDownLatch started = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		PlatformEventBus eventBus = new PlatformEventBus(Duration.ofMillis(100));
		Runnable revoke = eventBus.subscribe("blocking-plugin", new PlatformEventListener() {
			@Override
			public Class<? extends PlatformEvent> eventType() {
				return TestEvent.class;
			}

			@Override
			public void onEvent(PlatformEvent event) {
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
		try {
			eventBus.publish(new TestEvent());
			assertTrue(started.await(2, TimeUnit.SECONDS));
			assertTimeoutPreemptively(Duration.ofSeconds(2), () -> assertThrows(IllegalStateException.class, revoke::run));
			assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
				release.countDown();
				revoke.run();
			});
		} finally {
			release.countDown();
		}
	}

	private record TestEvent() implements PlatformEvent {
	}
}
