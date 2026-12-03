package dev.microkernel.api;

import java.util.Collection;

public interface PluginPermissionProvider {
	Collection<PluginPermission> permissions();
}