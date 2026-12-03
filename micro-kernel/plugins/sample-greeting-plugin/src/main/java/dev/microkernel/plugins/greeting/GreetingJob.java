package dev.microkernel.plugins.greeting;

import dev.microkernel.api.PluginJob;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
final class GreetingJob implements PluginJob {
	private final GreetingEventState state;

	GreetingJob(GreetingEventState state) {
		this.state = state;
	}

	@Override
	public String id() {
		return "greeting-heartbeat";
	}

	@Override
	public Duration interval() {
		return Duration.ofMillis(25);
	}

	@Override
	public void execute() {
		state.recordJob();
	}
}