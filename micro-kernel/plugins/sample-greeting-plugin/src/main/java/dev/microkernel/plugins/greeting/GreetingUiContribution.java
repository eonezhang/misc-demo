package dev.microkernel.plugins.greeting;

import dev.microkernel.api.PluginUiContribution;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
final class GreetingUiContribution implements PluginUiContribution {
	@Override
	public String route() {
		return "/greetings";
	}

	@Override
	public String label() {
		return "Greetings";
	}

	@Override
	public String entryAsset() {
		return "/plugins/sample-greeting/0.1.0-SNAPSHOT/assets/sample.js";
	}

	@Override
	public Set<String> requiredPermissions() {
		return Set.of("greeting.read");
	}
}