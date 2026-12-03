package dev.microkernel.core;

import org.springframework.context.ConfigurableApplicationContext;

public interface PluginContributionHandler {
	int order();

	PluginContribution apply(String pluginId, ConfigurableApplicationContext pluginContext);
}