package dev.microkernel.api;

import java.util.Collection;

public interface PluginMigrationProvider {
	Collection<String> locations();
}