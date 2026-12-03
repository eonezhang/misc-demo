package dev.microkernel.plugins.greeting;

import dev.microkernel.api.GreetingExtension;
import org.pf4j.Extension;
import org.springframework.stereotype.Component;

@Extension
@Component
public final class DefaultGreetingExtension implements GreetingExtension {
	private final GreetingMessage greetingMessage;

	public DefaultGreetingExtension(GreetingMessage greetingMessage) {
		this.greetingMessage = greetingMessage;
	}

	@Override
	public String greet() {
		return greetingMessage.value();
	}
}