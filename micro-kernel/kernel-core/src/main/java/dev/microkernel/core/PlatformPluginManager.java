package dev.microkernel.core;

import dev.microkernel.api.PluginLifecycle;
import org.pf4j.DefaultPluginManager;
import org.pf4j.ExtensionFactory;
import org.pf4j.PluginRuntimeException;
import org.pf4j.PluginState;
import org.pf4j.PluginWrapper;
import org.springframework.context.ApplicationContext;

import java.nio.file.Path;

public final class PlatformPluginManager extends DefaultPluginManager implements PluginLifecycle {
	private final PluginSpringContexts pluginSpringContexts;

	public PlatformPluginManager(Path pluginsDirectory, ApplicationContext parentContext) {
		super(pluginsDirectory);
		pluginSpringContexts = new PluginSpringContexts(parentContext);
		setSystemVersion("0.1.0");
	}

	@Override
	protected ExtensionFactory createExtensionFactory() {
		return new SpringExtensionFactory(this);
	}

	@Override
	public void startPlugin(PluginWrapper pluginWrapper) {
		pluginSpringContexts.start(pluginWrapper);
	}

	@Override
	public void stopPlugin(PluginWrapper pluginWrapper) {
		try {
			pluginSpringContexts.stop(pluginWrapper.getPluginId(), pluginWrapper.getPluginClassLoader());
		} catch (RuntimeException exception) {
			throw new PluginRuntimeException(exception,
					"Unable to stop plugin " + pluginWrapper.getPluginId());
		}
	}

	@Override
	protected boolean unloadPlugin(String pluginId, boolean unloadDependents, boolean resolveDependencies) {
		PluginWrapper plugin = getPlugin(pluginId);
		if (plugin != null && plugin.getPluginState() == PluginState.FAILED) {
			return false;
		}
		return super.unloadPlugin(pluginId, unloadDependents, resolveDependencies);
	}

	@Override
	protected PluginState stopPlugin(String pluginId, boolean stopDependents) {
		PluginState state = super.stopPlugin(pluginId, stopDependents);
		if (state == PluginState.FAILED) {
			Throwable failure = getPlugin(pluginId).getFailedException();
			throw new PluginRuntimeException(failure, "Unable to stop plugin " + pluginId);
		}
		if (state == PluginState.STOPPED) {
			stopPlugin(getPlugin(pluginId));
		}
		return state;
	}

	<T> T getExtensionBean(Class<T> extensionClass) {
		PluginWrapper pluginWrapper = whichPlugin(extensionClass);
		if (pluginWrapper == null) {
			throw new IllegalStateException("No owning plugin found for extension " + extensionClass.getName());
		}
		return pluginSpringContexts.getBean(pluginWrapper.getPluginId(), extensionClass);
	}
}