package dev.microkernel.testplugin;

import dev.microkernel.api.PluginMigrationProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class UpgradeTestConfiguration {
	@Bean
	PluginMigrationProvider upgradeTestMigrationProvider() {
		return () -> List.of("classpath:db/upgrade-test");
	}
}
