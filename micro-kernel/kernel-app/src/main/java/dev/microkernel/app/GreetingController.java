package dev.microkernel.app;

import dev.microkernel.api.GreetingExtension;
import dev.microkernel.api.GreetingRequested;
import dev.microkernel.core.PlatformEventBus;
import dev.microkernel.core.PluginRuntime;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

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
		try {
			return pluginRuntime.greetingExtensions().stream()
					.map(extension -> pluginRuntime.invokeExtension(extension, GreetingExtension::greet))
					.toList();
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), exception);
		}
	}
}