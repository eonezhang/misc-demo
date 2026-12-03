package dev.microkernel.api;

import java.util.Set;

public interface PluginUiContribution {
	String route();

	String label();

	String entryAsset();

	Set<String> requiredPermissions();
}