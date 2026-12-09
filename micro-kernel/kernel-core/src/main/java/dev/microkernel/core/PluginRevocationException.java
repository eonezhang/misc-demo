package dev.microkernel.core;

public final class PluginRevocationException extends IllegalStateException {
	public PluginRevocationException(String pluginId, Throwable cause) {
		super("Plugin '" + pluginId + "' contributions could not be fully revoked", cause);
	}
}
