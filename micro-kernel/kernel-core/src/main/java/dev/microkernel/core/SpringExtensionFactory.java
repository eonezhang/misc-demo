package dev.microkernel.core;

import org.pf4j.ExtensionFactory;

final class SpringExtensionFactory implements ExtensionFactory {
	private final PlatformPluginManager pluginManager;

	SpringExtensionFactory(PlatformPluginManager pluginManager) {
		this.pluginManager = pluginManager;
	}

	@Override
	public <T> T create(Class<T> extensionClass) {
		return pluginManager.getExtensionBean(extensionClass);
	}
}