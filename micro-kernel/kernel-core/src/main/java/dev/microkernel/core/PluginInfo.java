package dev.microkernel.core;

public record PluginInfo(String id, String version, String state, String description, String requires) {
}