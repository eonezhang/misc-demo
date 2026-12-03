package dev.microkernel.app;

import dev.microkernel.core.PluginRuntime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

@Configuration(proxyBeanMethods = false)
public class PluginConfiguration {
	@Bean(initMethod = "start", destroyMethod = "close")
	PluginRuntime pluginRuntime(@Value("${platform.plugins.directory:plugins}") String pluginsDirectory,
			ApplicationContext parentContext) {
		return new PluginRuntime(Path.of(pluginsDirectory), parentContext);
	}
}