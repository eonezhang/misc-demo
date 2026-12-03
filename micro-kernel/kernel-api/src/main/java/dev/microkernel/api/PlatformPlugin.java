package dev.microkernel.api;

import org.pf4j.Plugin;
import org.pf4j.PluginManager;
import org.pf4j.PluginWrapper;

public abstract class PlatformPlugin extends Plugin {
	private final PluginWrapper pluginWrapper;

	@SuppressWarnings("deprecation")
	protected PlatformPlugin(PluginWrapper pluginWrapper) {
		super(pluginWrapper);
		this.pluginWrapper = pluginWrapper;
	}

	@Override
	public final void start() {
		lifecycle().startPlugin(pluginWrapper);
	}

	@Override
	public final void stop() {
		lifecycle().stopPlugin(pluginWrapper);
	}

	private PluginLifecycle lifecycle() {
		PluginManager pluginManager = pluginWrapper.getPluginManager();
		if (pluginManager instanceof PluginLifecycle lifecycle) {
			return lifecycle;
		}
		throw new IllegalStateException("PlatformPlugin requires a PluginLifecycle manager");
	}
}