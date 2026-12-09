package dev.microkernel.core;

import dev.microkernel.api.PluginLifecycle;
import org.pf4j.DefaultPluginManager;
import org.pf4j.ExtensionFactory;
import org.pf4j.PluginRuntimeException;
import org.pf4j.PluginState;
import org.pf4j.PluginWrapper;
import org.springframework.context.ApplicationContext;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class PlatformPluginManager extends DefaultPluginManager implements PluginLifecycle {
	private final PluginSpringContexts pluginSpringContexts;
	private final PluginInvocationTracker invocationTracker;

	public PlatformPluginManager(Path pluginsDirectory, ApplicationContext parentContext) {
		this(pluginsDirectory, parentContext, Duration.ofSeconds(10));
	}

	PlatformPluginManager(Path pluginsDirectory, ApplicationContext parentContext, Duration drainTimeout) {
		super(pluginsDirectory);
		invocationTracker = new PluginInvocationTracker(drainTimeout);
		pluginSpringContexts = new PluginSpringContexts(parentContext, invocationTracker);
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
			if (pluginSpringContexts.retainsFailedPlugin(pluginWrapper.getPluginId())) {
				pluginWrapper.setPluginState(PluginState.FAILED);
				pluginWrapper.setFailedException(exception);
			}
			throw new PluginRuntimeException(exception,
					"Unable to stop plugin " + pluginWrapper.getPluginId());
		}
	}

	@Override
	protected boolean unloadPlugin(String pluginId, boolean unloadDependents, boolean resolveDependencies) {
		PluginWrapper plugin = getPlugin(pluginId);
		if (plugin != null && plugin.getPluginState() == PluginState.FAILED
				&& pluginSpringContexts.retainsFailedPlugin(pluginId)) {
			return false;
		}
		return super.unloadPlugin(pluginId, unloadDependents, resolveDependencies);
	}

	@Override
	public <T> List<Class<? extends T>> getExtensionClasses(Class<T> type) {
		List<Class<? extends T>> extensions = new ArrayList<>(super.getExtensionClasses(type));
		getPlugins(PluginState.FAILED).stream()
				.filter(plugin -> isServing(plugin.getPluginId()))
				.forEach(plugin -> extensions.addAll(getExtensionClasses(type, plugin.getPluginId())));
		return extensions;
	}

	@Override
	public <T> List<Class<? extends T>> getExtensionClasses(Class<T> type, String pluginId) {
		PluginWrapper plugin = getPlugin(pluginId);
		if (plugin != null && plugin.getPluginState() == PluginState.FAILED && isServing(pluginId)) {
			return extensionClasses(type, pluginId);
		}
		return super.getExtensionClasses(type, pluginId);
	}

	@Override
	public <T> List<T> getExtensions(Class<T> type) {
		if (type == null) {
			throw new IllegalArgumentException("Extension type must not be null");
		}
		return getExtensionClasses(type).stream()
				.map(extensionClass -> type.cast(getExtensionFactory().create(extensionClass)))
				.toList();
	}

	@Override
	public <T> List<T> getExtensions(Class<T> type, String pluginId) {
		if (type == null) {
			throw new IllegalArgumentException("Extension type must not be null");
		}
		return getExtensionClasses(type, pluginId).stream()
				.map(extensionClass -> type.cast(getExtensionFactory().create(extensionClass)))
				.toList();
	}

	@Override
	protected PluginState stopPlugin(String pluginId, boolean stopDependents) {
		PluginWrapper plugin = getPlugin(pluginId);
		if (plugin != null && plugin.getPluginState() == PluginState.FAILED
				&& pluginSpringContexts.retainsFailedPlugin(pluginId)) {
			stopPlugin(plugin);
			if (pluginSpringContexts.retainsFailedPlugin(pluginId)) {
				throw new PluginRuntimeException(plugin.getFailedException(), "Unable to stop plugin " + pluginId);
			}
			plugin.setPluginState(PluginState.STOPPED);
			plugin.setFailedException(null);
			return PluginState.STOPPED;
		}
		return super.stopPlugin(pluginId, stopDependents);
	}

	PluginInvocationTracker invocations() {
		return invocationTracker;
	}

	boolean retainsFailedPlugin(String pluginId) {
		return pluginSpringContexts.retainsFailedPlugin(pluginId);
	}

	boolean isServing(String pluginId) {
		return pluginSpringContexts.isRestored(pluginId);
	}

	private <T> List<Class<? extends T>> extensionClasses(Class<T> type, String pluginId) {
		List<Class<? extends T>> extensions = new ArrayList<>();
		for (String className : getExtensionClassNames(pluginId)) {
			try {
				Class<?> extension = getPluginClassLoader(pluginId).loadClass(className);
				if (type.isAssignableFrom(extension)) {
					extensions.add(extension.asSubclass(type));
				}
			} catch (ClassNotFoundException exception) {
				throw new PluginRuntimeException(exception, "Unable to load extension " + className);
			}
		}
		return extensions;
	}

	<T> T getExtensionBean(Class<T> extensionClass) {
		PluginWrapper pluginWrapper = whichPlugin(extensionClass);
		if (pluginWrapper == null) {
			throw new IllegalStateException("No owning plugin found for extension " + extensionClass.getName());
		}
		return pluginSpringContexts.getBean(pluginWrapper.getPluginId(), extensionClass);
	}
}