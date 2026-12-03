package dev.microkernel.core;

import dev.microkernel.api.PluginUiEntry;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class PluginUiRegistry {
	private final ConcurrentMap<String, List<PluginUiEntry>> entriesByPlugin = new ConcurrentHashMap<>();

	public void register(String pluginId, Collection<PluginUiEntry> entries) {
		if (entriesByPlugin.putIfAbsent(pluginId, List.copyOf(entries)) != null) {
			throw new IllegalStateException("UI contributions already registered for plugin " + pluginId);
		}
	}

	public void unregister(String pluginId) {
		entriesByPlugin.remove(pluginId);
	}

	public List<PluginUiEntry> visibleTo(Set<String> authorities) {
		return entriesByPlugin.values().stream()
				.flatMap(Collection::stream)
				.filter(entry -> entry.requiredPermissions().stream()
						.allMatch(code -> authorities.contains(PluginPermissionRegistry.authority(entry.pluginId(), code))))
				.sorted(Comparator.comparing(PluginUiEntry::pluginId).thenComparing(PluginUiEntry::route))
				.toList();
	}
}