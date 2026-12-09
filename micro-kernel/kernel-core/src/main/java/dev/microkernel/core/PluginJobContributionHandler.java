package dev.microkernel.core;

import dev.microkernel.api.PluginJob;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.ArrayList;
import java.util.List;

public final class PluginJobContributionHandler implements PluginContributionHandler {
	private final PluginJobScheduler jobScheduler;

	public PluginJobContributionHandler(PluginJobScheduler jobScheduler) {
		this.jobScheduler = jobScheduler;
	}

	@Override
	public int order() {
		return 200;
	}

	@Override
	public PluginContribution apply(String pluginId, ConfigurableApplicationContext pluginContext) {
		List<PluginJob> jobs = List.copyOf(pluginContext.getBeansOfType(PluginJob.class).values());
		List<PluginJobScheduler.JobControl> registrations = new ArrayList<>();
		return new PluginContribution() {
			@Override
			public void activate() {
				jobs.forEach(job -> registrations.add(jobScheduler.schedule(pluginId, job)));
			}

			@Override
			public void restore() {
				registrations.forEach(PluginJobScheduler.JobControl::resume);
			}

			@Override
			public void completeRevoke() {
				registrations.forEach(PluginJobScheduler.JobControl::close);
			}

			@Override
			public void revoke() {
				RuntimeException failure = null;
				for (int index = registrations.size() - 1; index >= 0; index--) {
					try {
						registrations.get(index).pause();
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