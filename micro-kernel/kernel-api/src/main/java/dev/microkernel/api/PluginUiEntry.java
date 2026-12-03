package dev.microkernel.api;

import java.util.Set;

public record PluginUiEntry(String pluginId, String route, String label, String entryAsset,
		Set<String> requiredPermissions) {
}