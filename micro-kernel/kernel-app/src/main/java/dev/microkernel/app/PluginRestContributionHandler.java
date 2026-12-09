package dev.microkernel.app;

import dev.microkernel.core.PluginContribution;
import dev.microkernel.core.PluginContributionHandler;
import org.springframework.context.ConfigurableApplicationContext;
import java.time.Duration;
import java.util.List;

public final class PluginRestContributionHandler implements PluginContributionHandler {
	private final PluginRequestMappingHandlerMapping handlerMapping;
	private final PluginRequestTracker requestTracker;
	private final Duration drainTimeout;

	public PluginRestContributionHandler(PluginRequestMappingHandlerMapping handlerMapping,
			PluginRequestTracker requestTracker, Duration drainTimeout) {
		this.handlerMapping = handlerMapping;
		this.requestTracker = requestTracker;
		this.drainTimeout = drainTimeout;
	}

	@Override
	public int order() {
		return 300;
	}

	@Override
	public PluginContribution apply(String pluginId, ConfigurableApplicationContext pluginContext) {
		List<PluginRequestMappingHandlerMapping.PluginRoute> mappings = handlerMapping.registerPluginControllers(
				pluginId, pluginContext, requestTracker);
		return new PluginContribution() {
			private List<PluginRequestMappingHandlerMapping.PluginRoute> activeMappings = mappings;
			@Override
			public void activate() {
				requestTracker.activate(pluginId);
			}

			@Override
			public void restore() {
				if (activeMappings.isEmpty() && !mappings.isEmpty()) {
					mappings.forEach(route -> handlerMapping.registerMapping(
							route.mapping(), route.controller(), route.method()));
					activeMappings = mappings;
				}
				requestTracker.activate(pluginId);
			}

			@Override
			public void revoke() {
				requestTracker.beginDrain(pluginId);
				requestTracker.awaitDrained(pluginId, drainTimeout);
			}

			@Override
			public void completeRevoke() {
				activeMappings.forEach(route -> handlerMapping.unregisterMapping(route.mapping()));
				try {
					requestTracker.finishDrain(pluginId);
					activeMappings = List.of();
				} catch (RuntimeException exception) {
					activeMappings.forEach(route -> handlerMapping.registerMapping(
							route.mapping(), route.controller(), route.method()));
					throw exception;
				}
			}
		};
	}
}