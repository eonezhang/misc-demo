package dev.microkernel.plugins.greeting;

import dev.microkernel.api.PluginPermission;
import dev.microkernel.api.PluginPermissionProvider;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

@Component
final class GreetingPermissionProvider implements PluginPermissionProvider {
	@Override
	public Collection<PluginPermission> permissions() {
		return List.of(new PluginPermission("greeting.read", "Read greeting plugin data"));
	}
}