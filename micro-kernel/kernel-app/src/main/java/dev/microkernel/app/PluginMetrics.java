package dev.microkernel.app;

import dev.microkernel.core.PluginInfo;
import dev.microkernel.core.PluginRuntime;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public final class PluginMetrics {
	private final MeterRegistry meterRegistry;
	private final PluginRuntime pluginRuntime;
	private final Map<String, Meter> pluginGauges = new ConcurrentHashMap<>();

	public PluginMetrics(MeterRegistry meterRegistry, PluginRuntime pluginRuntime) {
		this.meterRegistry = meterRegistry;
		this.pluginRuntime = pluginRuntime;
		Gauge.builder("platform.plugins.started", pluginRuntime,
				runtime -> runtime.plugins().stream().filter(plugin -> plugin.state().equals("STARTED")).count())
				.register(meterRegistry);
		synchronizePluginGauges();
	}

	public void record(String operation, String pluginId, String outcome) {
		Counter.builder("platform.plugin.lifecycle")
				.tag("operation", operation)
				.tag("plugin", pluginId)
				.tag("outcome", outcome)
				.register(meterRegistry)
				.increment();
		synchronizePluginGauges();
	}

	private synchronized void synchronizePluginGauges() {
		Set<String> currentIds = new HashSet<>();
		for (PluginInfo plugin : pluginRuntime.plugins()) {
			currentIds.add(plugin.id());
			pluginGauges.computeIfAbsent(plugin.id(), pluginId -> Gauge.builder("platform.plugin.started",
					() -> pluginRuntime.plugin(pluginId)
							.filter(info -> info.state().equals("STARTED"))
							.map(ignored -> 1.0)
							.orElse(0.0))
					.tag("plugin", pluginId)
					.register(meterRegistry));
		}
		pluginGauges.keySet().removeIf(pluginId -> {
			if (currentIds.contains(pluginId)) {
				return false;
			}
			Meter gauge = pluginGauges.get(pluginId);
			if (gauge != null) {
				meterRegistry.remove(gauge);
			}
			return true;
		});
	}
}