package dev.microkernel.plugins.greeting;

import dev.microkernel.api.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/sample")
final class SamplePluginController {
	private final GreetingEventState state;
	private final GreetingDataStore greetingDataStore;

	SamplePluginController(GreetingEventState state, GreetingDataStore greetingDataStore) {
		this.state = state;
		this.greetingDataStore = greetingDataStore;
	}

	@GetMapping("/hello")
	@RequiresPermission("greeting.read")
	String hello() {
		return "Hello from a plugin route";
	}

	@GetMapping("/events")
	@RequiresPermission("greeting.read")
	int eventCount() {
		return state.eventCount();
	}

	@GetMapping("/job-ran")
	@RequiresPermission("greeting.read")
	Map<String, Boolean> jobRan() {
		return Map.of("ran", state.jobHasRun());
	}

	@GetMapping("/data-count")
	@RequiresPermission("greeting.read")
	Map<String, Integer> dataCount() {
		return Map.of("count", greetingDataStore.count());
	}
}