package dev.microkernel.plugins.greeting;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

@Component
final class GreetingEventState {
	private final AtomicInteger eventCount = new AtomicInteger();
	private final AtomicInteger jobCount = new AtomicInteger();

	void recordEvent() {
		eventCount.incrementAndGet();
	}

	void recordJob() {
		jobCount.incrementAndGet();
	}

	int eventCount() {
		return eventCount.get();
	}

	boolean jobHasRun() {
		return jobCount.get() > 0;
	}
}