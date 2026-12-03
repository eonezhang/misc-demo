package dev.microkernel.core;

import dev.microkernel.api.PlatformEventListener;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.ArrayList;
import java.util.List;

public final class PluginEventContributionHandler implements PluginContributionHandler {
	private final PlatformEventBus eventBus;

	public PluginEventContributionHandler(PlatformEventBus eventBus) {
		this.eventBus = eventBus;
	}

	@Override
	public int order() {
		return 100;
	}

	@Override
	public PluginContribution apply(String pluginId, ConfigurableApplicationContext pluginContext) {
		List<PlatformEventListener> listeners = List.copyOf(
				pluginContext.getBeansOfType(PlatformEventListener.class).values());
		List<Runnable> unsubscribe = new ArrayList<>();
		return new PluginContribution() {
			@Override
			public void activate() {
				listeners.forEach(listener -> unsubscribe.add(eventBus.subscribe(pluginId, listener)));
			}

			@Override
			public void revoke() {
				RuntimeException failure = null;
				for (int index = unsubscribe.size() - 1; index >= 0; index--) {
					try {
						unsubscribe.get(index).run();
					} catch (RuntimeException exception) {
						if (failure == null) {
							failure = exception;
						} else {
							failure.addSuppressed(exception);
						}
					}
				}
				if (failure != null) {
					throw failure;
				}
			}
		};
	}
}