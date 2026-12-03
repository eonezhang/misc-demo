package dev.microkernel.app;

import dev.microkernel.core.PluginContribution;
import dev.microkernel.core.PluginContributionHandler;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;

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
		List<RequestMappingInfo> mappings = handlerMapping.registerPluginControllers(pluginId, pluginContext,
				requestTracker);
		return new PluginContribution() {
			@Override
			public void activate() {
				requestTracker.activate(pluginId);
			}

			@Override
			public void revoke() {
				requestTracker.beginDrain(pluginId);
				mappings.forEach(handlerMapping::unregisterMapping);
				requestTracker.drain(pluginId, drainTimeout);
			}
		};
	}
}