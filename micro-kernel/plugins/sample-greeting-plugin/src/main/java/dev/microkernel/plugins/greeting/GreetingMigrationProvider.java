package dev.microkernel.plugins.greeting;

import dev.microkernel.api.PluginMigrationProvider;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
final class GreetingMigrationProvider implements PluginMigrationProvider {
	@Override
	public List<String> locations() {
		return List.of("classpath:db/migration");
	}
}