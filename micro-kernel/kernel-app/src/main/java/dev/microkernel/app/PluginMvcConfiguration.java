package dev.microkernel.app;

import org.springframework.boot.webmvc.autoconfigure.WebMvcRegistrations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
public class PluginMvcConfiguration implements WebMvcConfigurer {
	private final PluginRequestTracker requestTracker;

	public PluginMvcConfiguration(PluginRequestTracker requestTracker) {
		this.requestTracker = requestTracker;
	}

	@Bean
	WebMvcRegistrations pluginWebMvcRegistrations() {
		return new WebMvcRegistrations() {
			@Override
			public PluginRequestMappingHandlerMapping getRequestMappingHandlerMapping() {
				return new PluginRequestMappingHandlerMapping();
			}
		};
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(requestTracker);
	}
}