package dev.microkernel.core;

import dev.microkernel.api.PluginUiContribution;
import dev.microkernel.api.PluginUiEntry;
import dev.microkernel.api.PluginPermissionProvider;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class PluginUiContributionHandler implements PluginContributionHandler {
	private static final Pattern ROUTE_PATTERN = Pattern.compile("/[A-Za-z0-9/_-]{1,128}");
	private final PluginUiRegistry uiRegistry;

	public PluginUiContributionHandler(PluginUiRegistry uiRegistry) {
		this.uiRegistry = uiRegistry;
	}

	@Override
	public int order() {
		return 250;
	}

	@Override
	public PluginContribution apply(String pluginId, ConfigurableApplicationContext pluginContext) {
		Set<String> declaredPermissions = pluginContext.getBeansOfType(PluginPermissionProvider.class).values().stream()
				.flatMap(provider -> provider.permissions().stream())
				.map(permission -> permission.code())
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
		List<PluginUiEntry> entries = pluginContext.getBeansOfType(PluginUiContribution.class).values().stream()
				.map(contribution -> toEntry(pluginId, contribution, declaredPermissions))
				.toList();
		return new PluginContribution() {
			@Override
			public void activate() {
				uiRegistry.register(pluginId, entries);
			}

			@Override
			public void restore() {
				activate();
			}

			@Override
			public void revoke() {
				uiRegistry.unregister(pluginId);
			}
		};
	}

	private PluginUiEntry toEntry(String pluginId, PluginUiContribution contribution, Set<String> declaredPermissions) {
		String assetPrefix = "/plugins/" + pluginId + "/";
		String entryAsset = contribution.entryAsset();
		if (!ROUTE_PATTERN.matcher(contribution.route()).matches() || contribution.route().contains("..")
				|| contribution.label().isBlank() || entryAsset == null || !entryAsset.startsWith(assetPrefix)
				|| !entryAsset.contains("/assets/")
				|| !declaredPermissions.containsAll(contribution.requiredPermissions())) {
			throw new IllegalArgumentException("Invalid UI contribution from plugin " + pluginId);
		}
		return new PluginUiEntry(pluginId, contribution.route(), contribution.label(), entryAsset,
				Set.copyOf(contribution.requiredPermissions()));
	}
}