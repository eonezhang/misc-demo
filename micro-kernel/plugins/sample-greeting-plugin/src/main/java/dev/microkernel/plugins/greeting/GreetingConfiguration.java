package dev.microkernel.plugins.greeting;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class GreetingConfiguration {
	@Bean
	GreetingMessage greetingMessage() {
		return new GreetingMessage("Hello from a PF4J plugin");
	}
}