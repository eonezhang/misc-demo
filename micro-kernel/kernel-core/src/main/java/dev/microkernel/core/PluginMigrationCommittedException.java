package dev.microkernel.core;

public final class PluginMigrationCommittedException extends IllegalStateException {
	public PluginMigrationCommittedException(String pluginId, Throwable cause) {
		super("Plugin '" + pluginId + "' failed after database migration committed or commit state unknown; "
				+ "forward fix required", cause);
	}
}
