package dev.microkernel.core;

import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

final class PluginContributionRegistry {
	private final ApplicationContext parentContext;
	private final ConcurrentMap<String, Generation> generations = new ConcurrentHashMap<>();

	PluginContributionRegistry(ApplicationContext parentContext) {
		this.parentContext = parentContext;
	}

	void apply(String pluginId, ConfigurableApplicationContext pluginContext) {
		Generation generation = new Generation(pluginId);
		if (generations.putIfAbsent(pluginId, generation) != null) {
			throw new IllegalStateException("Contributions already applied for plugin " + pluginId);
		}
		synchronized (generation) {
			try {
				parentContext.getBeansOfType(PluginContributionHandler.class).values().stream()
						.sorted(Comparator.comparingInt(PluginContributionHandler::order))
						.map(handler -> handler.apply(pluginId, pluginContext))
						.forEach(contribution -> {
							generation.entries.add(new Entry(contribution));
							generation.committed |= contribution.hasCommittedChanges();
						});
			} catch (RuntimeException exception) {
				generation.committed |= findCause(exception, PluginMigrationCommittedException.class) != null;
				throw compensateFailedStart(generation, exception);
			}
		}
	}

	void activate(String pluginId) {
		Generation generation = generations.get(pluginId);
		synchronized (generation) {
			try {
				generation.entries.forEach(entry -> entry.contribution.activate());
				generation.activated = true;
			} catch (RuntimeException exception) {
				throw compensateFailedStart(generation, exception);
			}
		}
	}

	/**
	 * Stops admitting new work for every contribution and waits for the in-flight work it owns.
	 * The extension tracker must stay open until this returns: requests, jobs and listeners that are
	 * still finishing may legitimately call back into the plugin. Closing it earlier makes those
	 * calls fail with "not accepting extension invocations" while the plugin still looks alive.
	 */
	void revoke(String pluginId) {
		Generation generation = generations.get(pluginId);
		if (generation == null) {
			return;
		}
		synchronized (generation) {
			generation.restorationFailed = false;
			generation.stopping = true;
			try {
				for (int index = generation.entries.size() - 1; index >= 0; index--) {
					Entry entry = generation.entries.get(index);
					if (entry.state == State.PAUSED) {
						continue;
					}
					try {
						entry.contribution.revoke();
						entry.state = State.PAUSED;
					} catch (RuntimeException exception) {
						entry.revokeAttempted = true;
						throw failOrRestore(generation, exception);
					}
				}
				// Every contribution is paused, so this generation must not be reported as active even
				// though the irreversible cleanup has not run yet.
				generation.paused = true;
			} finally {
				generation.stopping = false;
			}
		}
	}

	/** Irreversible cleanup, only valid once {@link #revoke} has paused every contribution. */
	void completeRevoke(String pluginId) {
		Generation generation = generations.get(pluginId);
		if (generation == null) {
			return;
		}
		synchronized (generation) {
			generation.stopping = true;
			try {
				for (int index = generation.entries.size() - 1; index >= 0; index--) {
					Entry entry = generation.entries.get(index);
					if (entry.state == State.COMPLETED) {
						continue;
					}
					try {
						entry.contribution.completeRevoke();
						entry.state = State.COMPLETED;
					} catch (RuntimeException exception) {
						entry.completionAttempted = true;
						throw failOrRestore(generation, exception);
					}
				}
				generations.remove(pluginId, generation);
			} finally {
				generation.stopping = false;
			}
		}
	}

	/**
	 * Reopens a generation that was paused by {@link #revoke} but never finally cleaned up. Entries
	 * already cleaned up by {@link #completeRevoke} cannot come back, so they keep the generation
	 * unserviceable rather than reporting a half-restored plugin as healthy.
	 */
	void restore(String pluginId) {
		Generation generation = generations.get(pluginId);
		if (generation == null) {
			return;
		}
		synchronized (generation) {
			if (!isRestorable(generation)) {
				throw new PluginRevocationException(pluginId,
						new IllegalStateException("Contributions were already finalized and cannot be restored"));
			}
			RuntimeException failure = restorePausedEntries(generation);
			if (failure != null) {
				throw new PluginRevocationException(pluginId, failure);
			}
			generation.paused = false;
		}
	}

	/** A generation is restorable while at least one entry is only paused and none are finalized. */
	private static boolean isRestorable(Generation generation) {
		return generation.entries.stream().noneMatch(entry -> entry.state == State.COMPLETED);
	}

	/**
	 * Calls {@code restore()} on every paused entry and rewinds it to ACTIVE. Returns the first
	 * failure with the rest suppressed, or {@code null} when every entry came back.
	 */
	private static RuntimeException restorePausedEntries(Generation generation) {
		RuntimeException failure = null;
		for (Entry entry : generation.entries) {
			if (entry.state != State.PAUSED) {
				continue;
			}
			try {
				entry.contribution.restore();
				entry.state = State.ACTIVE;
				entry.revokeAttempted = false;
				entry.completionAttempted = false;
			} catch (RuntimeException restoreFailure) {
				generation.restorationFailed = true;
				if (failure == null) {
					failure = restoreFailure;
				} else {
					failure.addSuppressed(restoreFailure);
				}
			}
		}
		return failure;
	}

	private RuntimeException failOrRestore(Generation generation, RuntimeException failure) {
		if (!generation.activated) {
			generation.restorationFailed = true;
			return new PluginRevocationException(generation.pluginId, failure);
		}
		for (Entry entry : generation.entries) {
			if (entry.state == State.COMPLETED) {
				generation.restorationFailed = true;
				continue;
			}
			if (entry.state == State.ACTIVE && !entry.revokeAttempted && !entry.completionAttempted) {
				continue;
			}
			try {
				entry.contribution.restore();
				entry.state = State.ACTIVE;
				entry.revokeAttempted = false;
				entry.completionAttempted = false;
			} catch (RuntimeException restoreFailure) {
				generation.restorationFailed = true;
				failure.addSuppressed(restoreFailure);
			}
		}
		// Only a fully restored generation may serve again; otherwise the paused flag stays set so
		// isActive() keeps reporting the plugin as unserviceable.
		if (!generation.restorationFailed) {
			generation.paused = false;
		}
		return new PluginRevocationException(generation.pluginId, failure);
	}

	private RuntimeException compensateFailedStart(Generation generation, RuntimeException failure) {
		boolean committed = generation.committed;
		for (int index = generation.entries.size() - 1; index >= 0; index--) {
			Entry entry = generation.entries.get(index);
			committed |= entry.contribution.hasCommittedChanges();
			if (generation.restorationFailed) {
				continue;
			}
			if (entry.state == State.ACTIVE) {
				try {
					entry.contribution.revoke();
					entry.state = State.PAUSED;
				} catch (RuntimeException revokeFailure) {
					entry.revokeAttempted = true;
					generation.restorationFailed = true;
					failure.addSuppressed(revokeFailure);
				}
			}
		}
		for (int index = generation.entries.size() - 1; index >= 0; index--) {
			Entry entry = generation.entries.get(index);
			if (generation.restorationFailed) {
				break;
			}
			if (entry.state != State.COMPLETED) {
				try {
					entry.contribution.completeRevoke();
					entry.state = State.COMPLETED;
				} catch (RuntimeException cleanupFailure) {
					entry.completionAttempted = true;
					generation.restorationFailed = true;
					failure.addSuppressed(cleanupFailure);
				}
			}
		}
		if (generation.restorationFailed) {
			PluginRevocationException incomplete = new PluginRevocationException(generation.pluginId,
					new IllegalStateException("Plugin contribution cleanup is incomplete", failure));
			failure.addSuppressed(incomplete);
		}
		if (committed) {
			return new PluginMigrationCommittedException(generation.pluginId, failure);
		}
		if (generation.restorationFailed) {
			return new PluginRevocationException(generation.pluginId, failure);
		}
		generations.remove(generation.pluginId, generation);
		return failure;
	}

	boolean hasContributions(String pluginId) {
		return generations.containsKey(pluginId);
	}

	boolean isActive(String pluginId) {
		Generation generation = generations.get(pluginId);
		return generation != null && generation.activated && !generation.stopping && !generation.paused
				&& !generation.restorationFailed;
	}

	boolean isCleanupIncomplete(String pluginId) {
		Generation generation = generations.get(pluginId);
		return generation != null && generation.restorationFailed;
	}

	void discard(String pluginId) {
		Generation generation = generations.get(pluginId);
		if (generation == null) {
			return;
		}
		synchronized (generation) {
			if (generation.entries.stream().anyMatch(entry -> entry.state != State.COMPLETED)) {
				throw new IllegalStateException("Contributions were not fully revoked: " + pluginId);
			}
			generations.remove(pluginId, generation);
		}
	}

	private static <T extends Throwable> T findCause(Throwable failure, Class<T> type) {
		for (Throwable current = failure; current != null; current = current.getCause()) {
			if (type.isInstance(current)) {
				return type.cast(current);
			}
		}
		return null;
	}

	private enum State {
		ACTIVE,
		PAUSED,
		COMPLETED
	}

	private static final class Generation {
		private final String pluginId;
		private final List<Entry> entries = new ArrayList<>();
		// Published state is read lock-free by isActive/isCleanupIncomplete, so it must be volatile.
		private volatile boolean activated;
		private volatile boolean stopping;
		private volatile boolean paused;
		private volatile boolean restorationFailed;
		private boolean committed;

		private Generation(String pluginId) {
			this.pluginId = pluginId;
		}
	}

	private static final class Entry {
		private final PluginContribution contribution;
		private State state = State.ACTIVE;
		private boolean revokeAttempted;
		private boolean completionAttempted;

		private Entry(PluginContribution contribution) {
			this.contribution = contribution;
		}
	}
}
