package dev.microkernel.app;

import dev.microkernel.core.PluginInfo;
import dev.microkernel.core.PluginRuntime;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Endpoint(id = "plugins")
public final class PluginActuatorEndpoint {
	private final PluginRuntime pluginRuntime;

	public PluginActuatorEndpoint(PluginRuntime pluginRuntime) {
		this.pluginRuntime = pluginRuntime;
	}

	@ReadOperation
	public PluginEndpointSnapshot plugins() {
		List<PluginInfo> plugins = pluginRuntime.plugins();
		return new PluginEndpointSnapshot(
				plugins.size(),
				plugins.stream().filter(plugin -> plugin.state().equals("STARTED")).count(),
				plugins.stream().filter(plugin -> plugin.state().equals("DISABLED")).count(),
				plugins.stream().filter(plugin -> plugin.state().equals("FAILED")).count(),
				plugins);
	}
}