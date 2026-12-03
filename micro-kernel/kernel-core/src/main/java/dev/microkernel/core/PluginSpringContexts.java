package dev.microkernel.core;

import org.pf4j.PluginWrapper;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

final class PluginSpringContexts {
	private final ApplicationContext parentContext;
	private final PluginContributionRegistry contributionRegistry;
	private final ConcurrentMap<String, AnnotationConfigApplicationContext> contexts = new ConcurrentHashMap<>();

	PluginSpringContexts(ApplicationContext parentContext) {
		this.parentContext = parentContext;
		contributionRegistry = new PluginContributionRegistry(parentContext);
	}

	void start(PluginWrapper pluginWrapper) {
		String pluginId = pluginWrapper.getPluginId();
		AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
		context.setParent(parentContext);
		ClassLoader pluginClassLoader = pluginWrapper.getPluginClassLoader();
		context.setClassLoader(pluginClassLoader);
		context.getEnvironment().getPropertySources().addFirst(
				new org.springframework.core.env.MapPropertySource("pluginSchema",
						java.util.Map.of("platform.plugin.schema",
								PluginMigrationContributionHandler.schemaName(pluginId))));
		Thread thread = Thread.currentThread();
		ClassLoader previousClassLoader = thread.getContextClassLoader();
		thread.setContextClassLoader(pluginClassLoader);
		try {
			context.scan(pluginWrapper.getPlugin().getClass().getPackageName());
			context.refresh();
			contributionRegistry.apply(pluginId, context);
			if (contexts.putIfAbsent(pluginId, context) != null) {
				throw new IllegalStateException("Spring context already started for plugin " + pluginId);
			}
			contributionRegistry.activate(pluginId);
		} catch (RuntimeException exception) {
			contexts.remove(pluginId, context);
			context.close();
			throw exception;
		} finally {
			thread.setContextClassLoader(previousClassLoader);
		}
	}

	void stop(String pluginId, ClassLoader pluginClassLoader) {
		AnnotationConfigApplicationContext context = contexts.get(pluginId);
		Thread thread = Thread.currentThread();
		ClassLoader previousClassLoader = thread.getContextClassLoader();
		thread.setContextClassLoader(pluginClassLoader);
		try {
			contributionRegistry.revoke(pluginId);
			if (context != null) {
				context.close();
				contexts.remove(pluginId, context);
			}
		} finally {
			thread.setContextClassLoader(previousClassLoader);
		}
	}

	<T> T getBean(String pluginId, Class<T> beanType) {
		AnnotationConfigApplicationContext context = contexts.get(pluginId);
		if (context == null) {
			throw new IllegalStateException("Spring context is not running for plugin " + pluginId);
		}
		return context.getBean(beanType);
	}
}