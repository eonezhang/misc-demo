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
		List<PlatformEventBus.SubscriptionControl> subscriptions = new ArrayList<>();
		return new PluginContribution() {
			@Override
			public void activate() {
				listeners.forEach(listener -> subscriptions.add(eventBus.subscribe(pluginId, listener)));
			}

			@Override
			public void restore() {
				subscriptions.forEach(PlatformEventBus.SubscriptionControl::resume);
			}

			@Override
			public void completeRevoke() {
				subscriptions.forEach(PlatformEventBus.SubscriptionControl::close);
			}

			@Override
			public void revoke() {
				RuntimeException failure = null;
				for (int index = subscriptions.size() - 1; index >= 0; index--) {
					try {
						subscriptions.get(index).pause();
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