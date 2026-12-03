package dev.microkernel.core;

public final class PluginMigrationCommittedException extends IllegalStateException {
	public PluginMigrationCommittedException(String pluginId, Throwable cause) {
		super("Plugin '" + pluginId + "' failed after database migration committed; forward fix required", cause);
	}
}
