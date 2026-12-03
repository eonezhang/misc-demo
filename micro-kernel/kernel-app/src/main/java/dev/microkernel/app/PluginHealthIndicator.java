package dev.microkernel.app;

import dev.microkernel.core.PluginInfo;
import dev.microkernel.core.PluginRuntime;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.List;

@Component("pluginsHealthIndicator")
public final class PluginHealthIndicator implements HealthIndicator {
	private final PluginRuntime pluginRuntime;

	public PluginHealthIndicator(PluginRuntime pluginRuntime) {
		this.pluginRuntime = pluginRuntime;
	}

	@Override
	public Health health() {
		List<PluginInfo> failed = pluginRuntime.plugins().stream()
				.filter(plugin -> plugin.state().equals("FAILED"))
				.toList();
		if (!failed.isEmpty()) {
			return Health.down()
					.withDetail("failedPlugins", failed.stream().map(PluginInfo::id).toList())
					.build();
		}
		return Health.up().withDetail("loadedPlugins", pluginRuntime.plugins().size()).build();
	}
}