package dev.microkernel.app;

import dev.microkernel.core.PlatformEventBus;
import dev.microkernel.core.PluginContributionHandler;
import dev.microkernel.core.PluginEventContributionHandler;
import dev.microkernel.core.PluginJobContributionHandler;
import dev.microkernel.core.PluginJobScheduler;
import dev.microkernel.core.PluginMigrationContributionHandler;
import dev.microkernel.core.PluginPermissionContributionHandler;
import dev.microkernel.core.PluginPermissionRegistry;
import dev.microkernel.core.PluginUiContributionHandler;
import dev.microkernel.core.PluginUiRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import javax.sql.DataSource;
import java.time.Duration;

@Configuration(proxyBeanMethods = false)
public class PluginContributionsConfiguration {
	@Bean
	PlatformEventBus platformEventBus() {
		return new PlatformEventBus();
	}

	@Bean(destroyMethod = "close")
	PluginJobScheduler pluginJobScheduler() {
		return new PluginJobScheduler();
	}

	@Bean
	PluginPermissionRegistry pluginPermissionRegistry() {
		return new PluginPermissionRegistry();
	}

	@Bean
	PluginUiRegistry pluginUiRegistry() {
		return new PluginUiRegistry();
	}

	@Bean
	PluginContributionHandler pluginMigrationContributionHandler(ObjectProvider<DataSource> dataSources) {
		return new PluginMigrationContributionHandler(dataSources);
	}

	@Bean
	PluginContributionHandler pluginPermissionContributionHandler(PluginPermissionRegistry permissionRegistry) {
		return new PluginPermissionContributionHandler(permissionRegistry);
	}

	@Bean
	PluginContributionHandler pluginEventContributionHandler(PlatformEventBus eventBus) {
		return new PluginEventContributionHandler(eventBus);
	}

	@Bean
	PluginContributionHandler pluginJobContributionHandler(PluginJobScheduler jobScheduler) {
		return new PluginJobContributionHandler(jobScheduler);
	}

	@Bean
	PluginContributionHandler pluginUiContributionHandler(PluginUiRegistry uiRegistry) {
		return new PluginUiContributionHandler(uiRegistry);
	}

	@Bean
	PluginContributionHandler pluginRestContributionHandler(
			@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping,
			PluginRequestTracker requestTracker,
			org.springframework.core.env.Environment environment) {
		if (!(handlerMapping instanceof PluginRequestMappingHandlerMapping pluginHandlerMapping)) {
			throw new IllegalStateException("Boot did not install the plugin request mapping handler");
		}
		Duration drainTimeout = environment.getProperty("platform.plugins.drain-timeout", Duration.class,
				Duration.ofSeconds(10));
		return new PluginRestContributionHandler(pluginHandlerMapping, requestTracker, drainTimeout);
	}
}