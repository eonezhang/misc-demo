package dev.microkernel.plugins.greeting;

import dev.microkernel.api.GreetingRequested;
import dev.microkernel.api.PlatformEvent;
import dev.microkernel.api.PlatformEventListener;
import org.springframework.stereotype.Component;

@Component
final class GreetingEventListener implements PlatformEventListener {
	private final GreetingEventState state;

	GreetingEventListener(GreetingEventState state) {
		this.state = state;
	}

	@Override
	public Class<? extends PlatformEvent> eventType() {
		return GreetingRequested.class;
	}

	@Override
	public void onEvent(PlatformEvent event) {
		state.recordEvent();
	}
}