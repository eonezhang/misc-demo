package dev.microkernel.core;

import dev.microkernel.api.PlatformEvent;
import dev.microkernel.api.PlatformEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentMap;
import java.util.Set;
import java.util.HashSet;

public final class PlatformEventBus {
	private static final Logger logger = LoggerFactory.getLogger(PlatformEventBus.class);
	private final ConcurrentMap<Class<? extends PlatformEvent>, CopyOnWriteArrayList<Subscription>> subscriptions =
			new ConcurrentHashMap<>();
	private final Duration stopTimeout;

	public PlatformEventBus() {
		this(Duration.ofSeconds(10));
	}

	PlatformEventBus(Duration stopTimeout) {
		this.stopTimeout = stopTimeout;
	}

	public interface SubscriptionControl {
		void pause();

		void resume();

		void close();
	}

	public SubscriptionControl subscribe(String pluginId, PlatformEventListener listener) {
		Subscription subscription = new Subscription(pluginId, listener);
		CopyOnWriteArrayList<Subscription> listeners = subscriptions.computeIfAbsent(
				listener.eventType(), ignored -> new CopyOnWriteArrayList<>());
		listeners.add(subscription);
		return new SubscriptionControl() {
			@Override
			public void pause() {
				subscription.pause(stopTimeout);
			}

			@Override
			public void resume() {
				subscription.resume();
			}

			@Override
			public void close() {
				subscription.finishClose();
				subscriptions.compute(listener.eventType(), (eventType, current) -> {
					if (current == null) {
						return null;
					}
					current.remove(subscription);
					return current.isEmpty() ? null : current;
				});
			}
		};
	}

	public void publish(PlatformEvent event) {
		Runnable dispatch = () -> subscriptions.forEach((eventType, listeners) -> {
			if (eventType.isInstance(event)) {
				listeners.forEach(subscription -> dispatchAsync(subscription, event));
			}
		});
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					dispatch.run();
				}
			});
		} else {
			dispatch.run();
		}
	}

	private void dispatchAsync(Subscription subscription, PlatformEvent event) {
		if (!subscription.enter()) {
			return;
		}
		try {
			Thread.ofVirtual().name("plugin-event-" + subscription.pluginId()).start(() -> {
				if (!subscription.registerThread()) {
					subscription.exit();
					return;
				}
				Thread thread = Thread.currentThread();
				ClassLoader previousClassLoader = thread.getContextClassLoader();
				thread.setContextClassLoader(subscription.listener().getClass().getClassLoader());
				try {
					subscription.listener().onEvent(event);
				} catch (RuntimeException exception) {
					logger.error("Plugin '{}' failed while handling event {}", subscription.pluginId(),
							event.getClass().getName(), exception);
				} finally {
					thread.setContextClassLoader(previousClassLoader);
					subscription.exit();
				}
			});
		} catch (RuntimeException exception) {
			logger.error("Unable to dispatch event {} to plugin '{}'", event.getClass().getName(),
					subscription.pluginId(), exception);
			subscription.exit();
		}
	}

	private static final class Subscription {
		private final String pluginId;
		private final PlatformEventListener listener;
		private int activeCalls;
		private boolean active = true;
		private boolean closed;
		private final Set<Thread> runningThreads = new HashSet<>();
		private final Set<Thread> interruptedThreads = new HashSet<>();

		private Subscription(String pluginId, PlatformEventListener listener) {
			this.pluginId = pluginId;
			this.listener = listener;
		}

		String pluginId() {
			return pluginId;
		}

		PlatformEventListener listener() {
			return listener;
		}

		synchronized boolean enter() {
			if (!active) {
				return false;
			}
			activeCalls++;
			return true;
		}

		synchronized boolean registerThread() {
			if (!active) {
				return false;
			}
			runningThreads.add(Thread.currentThread());
			return true;
		}

		synchronized void exit() {
			Thread current = Thread.currentThread();
			runningThreads.remove(current);
			interruptedThreads.remove(current);
			if (--activeCalls == 0) {
				notifyAll();
			}
		}

		synchronized void pause(Duration timeout) {
			active = false;
			runningThreads.stream()
					.filter(thread -> interruptedThreads.add(thread))
					.forEach(Thread::interrupt);
			long deadline = System.nanoTime() + timeout.toNanos();
			while (activeCalls > 0) {
				long remaining = deadline - System.nanoTime();
				if (remaining <= 0) {
					throw new IllegalStateException("Timed out waiting for plugin event listener to finish: " + pluginId);
				}
				try {
					wait(Math.max(1, TimeUnit.NANOSECONDS.toMillis(remaining)));
				} catch (InterruptedException exception) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException("Interrupted while closing plugin event listener: " + pluginId,
							exception);
				}
			}
		}

		synchronized void resume() {
			if (!closed) {
				active = true;
			}
		}

		synchronized void finishClose() {
			if (closed) {
				return;
			}
			if (active || activeCalls != 0) {
				throw new IllegalStateException("Event listener has not drained: " + pluginId);
			}
			closed = true;
		}
	}
}