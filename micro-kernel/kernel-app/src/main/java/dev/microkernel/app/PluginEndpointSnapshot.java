package dev.microkernel.app;

import dev.microkernel.core.PluginInfo;

import java.util.List;

public record PluginEndpointSnapshot(int total, long started, long disabled, long failed, List<PluginInfo> plugins) {
}