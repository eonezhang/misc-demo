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
	private final ConcurrentMap<String, List<PluginContribution>> contributions = new ConcurrentHashMap<>();

	PluginContributionRegistry(ApplicationContext parentContext) {
		this.parentContext = parentContext;
	}

	void apply(String pluginId, ConfigurableApplicationContext pluginContext) {
		List<PluginContribution> applied = new ArrayList<>();
		try {
			parentContext.getBeansOfType(PluginContributionHandler.class).values().stream()
					.sorted(Comparator.comparingInt(PluginContributionHandler::order))
					.map(handler -> handler.apply(pluginId, pluginContext))
					.forEach(applied::add);
			if (contributions.putIfAbsent(pluginId, applied) != null) {
				throw new IllegalStateException("Contributions already applied for plugin " + pluginId);
			}
		} catch (RuntimeException exception) {
			revokeAll(applied, exception);
			if (applied.stream().anyMatch(PluginContribution::hasCommittedChanges)) {
				throw new PluginMigrationCommittedException(pluginId, exception);
			}
			throw exception;
		}
	}

	void revoke(String pluginId) {
		List<PluginContribution> applied = contributions.get(pluginId);
		if (applied != null) {
			revokeAll(applied, null);
			contributions.remove(pluginId, applied);
		}
	}

	void activate(String pluginId) {
		List<PluginContribution> applied = contributions.get(pluginId);
		if (applied == null) {
			throw new IllegalStateException("No contributions applied for plugin " + pluginId);
		}
		try {
			applied.forEach(PluginContribution::activate);
		} catch (RuntimeException exception) {
			revokeAll(applied, exception);
			if (applied.stream().anyMatch(PluginContribution::hasCommittedChanges)) {
				throw new PluginMigrationCommittedException(pluginId, exception);
			}
			throw exception;
		}
	}

	private void revokeAll(List<PluginContribution> applied, RuntimeException originalFailure) {
		RuntimeException failure = originalFailure;
		for (int index = applied.size() - 1; index >= 0; index--) {
			try {
				applied.get(index).revoke();
			} catch (RuntimeException exception) {
				if (failure == null) {
					failure = exception;
				} else {
					failure.addSuppressed(exception);
				}
			}
		}
		if (originalFailure == null && failure != null) {
			throw failure;
		}
	}
}