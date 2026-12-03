package dev.microkernel.api;

import org.pf4j.PluginWrapper;

public interface PluginLifecycle {
	void startPlugin(PluginWrapper pluginWrapper);

	void stopPlugin(PluginWrapper pluginWrapper);
}