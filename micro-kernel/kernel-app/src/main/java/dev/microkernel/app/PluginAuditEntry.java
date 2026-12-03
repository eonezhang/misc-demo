package dev.microkernel.app;

import java.time.Instant;

public record PluginAuditEntry(Instant time, String actor, String operation, String pluginId,
		String version, String outcome) {
}