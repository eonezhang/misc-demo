package dev.microkernel.core;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

final class PluginInvocationTracker {
	private final Duration drainTimeout;
	private final Map<String, InvocationState> states = new HashMap<>();

	PluginInvocationTracker(Duration drainTimeout) {
		this.drainTimeout = drainTimeout;
	}

	Lease acquire(String pluginId) {
		// The map lookup and the counter increment stay under one lock so a concurrent remove()
		// cannot hand back a state that no longer tracks this plugin.
		synchronized (this) {
			InvocationState state = states.get(pluginId);
			if (state == null || !state.tryAcquire()) {
				throw new IllegalStateException("Plugin is not accepting extension invocations: " + pluginId);
			}
			return new Lease(state);
		}
	}

	void register(String pluginId) {
		synchronized (this) {
			states.putIfAbsent(pluginId, new InvocationState(pluginId));
		}
	}

	void activate(String pluginId) {
		stateFor(pluginId).resume();
	}

	void drain(String pluginId) {
		InvocationState state = stateFor(pluginId);
		try {
			state.drain(drainTimeout);
		} catch (RuntimeException exception) {
			state.resume();
			throw exception;
		}
	}

	boolean isActive(String pluginId) {
		InvocationState state;
		synchronized (this) {
			state = states.get(pluginId);
		}
		return state != null && state.isServing();
	}

	void restore(String pluginId) {
		InvocationState state;
		synchronized (this) {
			state = states.get(pluginId);
		}
		if (state != null) {
			state.resume();
		}
	}

	void remove(String pluginId) {
		synchronized (this) {
			states.remove(pluginId);
		}
	}

	private InvocationState stateFor(String pluginId) {
		synchronized (this) {
			return states.computeIfAbsent(pluginId, InvocationState::new);
		}
	}

	private static final class InvocationState {
		private final String pluginId;
		private int activeInvocations;
		private boolean draining = true;

		private InvocationState(String pluginId) {
			this.pluginId = pluginId;
		}

		private synchronized boolean tryAcquire() {
			if (draining) {
				return false;
			}
			activeInvocations++;
			return true;
		}

		private synchronized boolean isServing() {
			return !draining;
		}

		private synchronized void resume() {
			draining = false;
		}

		private void drain(Duration timeout) {
			synchronized (this) {
				draining = true;
			}
			awaitZero(timeout);
		}

		private synchronized void awaitZero(Duration timeout) {
			long deadline = System.nanoTime() + timeout.toNanos();
			while (activeInvocations > 0) {
				long remaining = deadline - System.nanoTime();
				if (remaining <= 0) {
					throw new IllegalStateException("Timed out waiting for extension invocations to finish: " + pluginId);
				}
				try {
					wait(Math.max(1, TimeUnit.NANOSECONDS.toMillis(remaining)));
				} catch (InterruptedException exception) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException("Interrupted while draining extension invocations: " + pluginId,
							exception);
				}
			}
		}

		private synchronized void release() {
			if (--activeInvocations == 0) {
				notifyAll();
			}
		}
	}

	static final class Lease implements AutoCloseable {
		private InvocationState state;

		private Lease(InvocationState state) {
			this.state = state;
		}

		@Override
		public synchronized void close() {
			if (state != null) {
				state.release();
				state = null;
			}
		}
	}
}
