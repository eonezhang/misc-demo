package dev.microkernel.app;

import dev.microkernel.api.GreetingExtension;
import dev.microkernel.api.GreetingRequested;
import dev.microkernel.core.PlatformEventBus;
import dev.microkernel.core.PluginRuntime;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/greetings")
public class GreetingController {
	private final PluginRuntime pluginRuntime;
	private final PlatformEventBus eventBus;

	public GreetingController(PluginRuntime pluginRuntime, PlatformEventBus eventBus) {
		this.pluginRuntime = pluginRuntime;
		this.eventBus = eventBus;
	}

	@GetMapping
	public List<String> greetings() {
		eventBus.publish(new GreetingRequested());
		return pluginRuntime.greetingExtensions().stream()
				.map(GreetingExtension::greet)
				.toList();
	}
}