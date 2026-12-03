package dev.microkernel.api;

import java.time.Duration;

public interface PluginJob {
	String id();

	Duration interval();

	void execute();
}