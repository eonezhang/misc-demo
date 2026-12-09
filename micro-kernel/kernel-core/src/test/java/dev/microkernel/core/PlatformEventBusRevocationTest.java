package dev.microkernel.core;

import dev.microkernel.api.PlatformEvent;
import dev.microkernel.api.PlatformEventListener;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformEventBusRevocationTest {
	@Test
	void restoresListenerAfterRevocationTimeout() throws Exception {
		BlockingListener listener = new BlockingListener();
		PlatformEventBus eventBus = new PlatformEventBus(Duration.ofMillis(100));
		var subscription = eventBus.subscribe("blocking-plugin", listener);
		try {
			listener.blockNextEvent();
			eventBus.publish(new TestEvent());
			assertTrue(listener.started.await(2, TimeUnit.SECONDS));
			assertTimeoutPreemptively(Duration.ofSeconds(2),
					() -> assertThrows(IllegalStateException.class, subscription::pause));

			subscription.resume();
			listener.release.countDown();
			listener.blockNextEvent();
			eventBus.publish(new TestEvent());
			assertTrue(listener.started.await(2, TimeUnit.SECONDS));
			assertEquals(2, listener.handledEvents.get());

			assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
				listener.release.countDown();
				subscription.pause();
				subscription.close();
			});
		} finally {
			listener.release.countDown();
		}
	}

	@Test
	void closedSubscriptionStaysRemovedAndCanBeClosedAgain() throws Exception {
		PlatformEventBus eventBus = new PlatformEventBus();
		AtomicInteger events = new AtomicInteger();
		var subscription = eventBus.subscribe("cleanup-test", listener(events));
		subscription.pause();
		subscription.close();
		subscription.resume();
		eventBus.publish(new TestEvent());
		assertTrue(waitForNoEvents(events));
		subscription.close();
	}

	private boolean waitForNoEvents(AtomicInteger events) throws InterruptedException {
		Thread.sleep(50);
		return events.get() == 0;
	}

	private PlatformEventListener listener(AtomicInteger events) {
		return new PlatformEventListener() {
			@Override
			public Class<? extends PlatformEvent> eventType() {
				return TestEvent.class;
			}

			@Override
			public void onEvent(PlatformEvent event) {
				events.incrementAndGet();
			}
		};
	}

	private static final class BlockingListener implements PlatformEventListener {
		private final AtomicInteger handledEvents = new AtomicInteger();
		private volatile CountDownLatch started = new CountDownLatch(0);
		private volatile CountDownLatch release = new CountDownLatch(0);

		private void blockNextEvent() {
			started = new CountDownLatch(1);
			release = new CountDownLatch(1);
		}

		@Override
		public Class<? extends PlatformEvent> eventType() {
			return TestEvent.class;
		}

		@Override
		public void onEvent(PlatformEvent event) {
			handledEvents.incrementAndGet();
			CountDownLatch currentStarted = started;
			CountDownLatch currentRelease = release;
			currentStarted.countDown();
			boolean interrupted = false;
			while (true) {
				try {
					currentRelease.await();
					break;
				} catch (InterruptedException exception) {
					interrupted = true;
				}
			}
			if (interrupted) {
				Thread.currentThread().interrupt();
			}
		}
	}

	private record TestEvent() implements PlatformEvent {
	}
}
