package dev.microkernel.core;

import dev.microkernel.api.PluginPermission;
import dev.microkernel.api.PluginPermissionProvider;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.ArrayList;
import java.util.List;

public final class PluginPermissionContributionHandler implements PluginContributionHandler {
	private final PluginPermissionRegistry permissionRegistry;

	public PluginPermissionContributionHandler(PluginPermissionRegistry permissionRegistry) {
		this.permissionRegistry = permissionRegistry;
	}

	@Override
	public int order() {
		return 50;
	}

	@Override
	public PluginContribution apply(String pluginId, ConfigurableApplicationContext pluginContext) {
		List<PluginPermission> permissions = new ArrayList<>();
		pluginContext.getBeansOfType(PluginPermissionProvider.class).values()
				.forEach(provider -> permissions.addAll(provider.permissions()));
		return new PluginContribution() {
			@Override
			public void activate() {
				permissionRegistry.register(pluginId, permissions);
			}

			@Override
			public void restore() {
				activate();
			}

			@Override
			public void revoke() {
				permissionRegistry.unregister(pluginId);
			}
		};
	}
}