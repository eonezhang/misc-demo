package dev.microkernel.api;

public interface PlatformEventListener {
	Class<? extends PlatformEvent> eventType();

	void onEvent(PlatformEvent event);
}