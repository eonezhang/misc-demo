package dev.microkernel.core;

import org.pf4j.PluginWrapper;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

final class PluginSpringContexts {
	private final ApplicationContext parentContext;
	private final PluginContributionRegistry contributionRegistry;
	private final PluginInvocationTracker invocationTracker;
	private final ConcurrentMap<String, AnnotationConfigApplicationContext> contexts = new ConcurrentHashMap<>();
	private final java.util.Set<String> retainedFailures = java.util.concurrent.ConcurrentHashMap.newKeySet();

	PluginSpringContexts(ApplicationContext parentContext, PluginInvocationTracker invocationTracker) {
		this.parentContext = parentContext;
		this.invocationTracker = invocationTracker;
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
								PluginMigrationContributionHandler.schemaName(pluginId),
								"plugin.version", pluginWrapper.getDescriptor().getVersion())));
		Thread thread = Thread.currentThread();
		ClassLoader previousClassLoader = thread.getContextClassLoader();
		thread.setContextClassLoader(pluginClassLoader);
		try {
			invocationTracker.register(pluginId);
			context.scan(pluginWrapper.getPlugin().getClass().getPackageName());
			context.refresh();
			contributionRegistry.apply(pluginId, context);
			if (contexts.putIfAbsent(pluginId, context) != null) {
				throw new IllegalStateException("Spring context already started for plugin " + pluginId);
			}
			contributionRegistry.activate(pluginId);
			invocationTracker.activate(pluginId);
		} catch (RuntimeException exception) {
			if (contributionRegistry.isCleanupIncomplete(pluginId)
					|| hasIncompleteRevocation(exception) && contributionRegistry.hasContributions(pluginId)) {
				contexts.putIfAbsent(pluginId, context);
				retainedFailures.add(pluginId);
				throw exception;
			}
			try {
				contributionRegistry.discard(pluginId);
			} finally {
				retainedFailures.remove(pluginId);
				invocationTracker.remove(pluginId);
				contexts.remove(pluginId, context);
				context.close();
			}
			throw exception;
		} finally {
			thread.setContextClassLoader(previousClassLoader);
		}
	}

	/**
	 * Stops a plugin without ever exposing a half-stopped window.
	 *
	 * <p>The stop is split into three ordered steps because each one closes a different door, and
	 * closing them out of order produces a window where the plugin still accepts work it can no
	 * longer serve:
	 *
	 * <ol>
	 * <li>{@code revoke} pauses every contribution, which rejects new REST requests, cancels
	 * scheduled work and unsubscribes listeners, then waits for their in-flight work to finish.
	 * Extension invocations stay admitted here on purpose: the requests and jobs being drained are
	 * exactly the code that calls back into the plugin.</li>
	 * <li>{@code invocationTracker.drain} closes extension admission once nothing is left that could
	 * want to call an extension.</li>
	 * <li>{@code completeRevoke} performs the irreversible cleanup, e.g. unregistering MVC routes and
	 * closing the plugin context.</li>
	 * </ol>
	 *
	 * <p>Any failure restores both trackers together, so a failed stop leaves a plugin that fully
	 * serves requests and extensions again instead of one that answers REST with 500s.
	 */
	void stop(String pluginId, ClassLoader pluginClassLoader) {
		AnnotationConfigApplicationContext context = contexts.get(pluginId);
		Thread thread = Thread.currentThread();
		ClassLoader previousClassLoader = thread.getContextClassLoader();
		thread.setContextClassLoader(pluginClassLoader);
		try {
			try {
				retainedFailures.remove(pluginId);
				contributionRegistry.revoke(pluginId);
			} catch (RuntimeException exception) {
				retainedFailures.add(pluginId);
				restoreTrackers(pluginId, exception);
				throw exception;
			}
			try {
				invocationTracker.drain(pluginId);
			} catch (RuntimeException exception) {
				retainedFailures.add(pluginId);
				restoreTrackers(pluginId, exception);
				throw exception;
			}
			try {
				contributionRegistry.completeRevoke(pluginId);
			} catch (RuntimeException exception) {
				retainedFailures.add(pluginId);
				// Contributions were already restored to ACTIVE by the registry; only the extension
				// admission needs reopening so the plugin can keep serving.
				restoreTrackers(pluginId, exception);
				throw exception;
			}
			if (context != null) {
				if (contributionRegistry.hasContributions(pluginId)) {
					throw new PluginRevocationException(pluginId,
							new IllegalStateException("Contributions have not been fully revoked"));
				}
				try {
					context.close();
				} catch (RuntimeException exception) {
					retainedFailures.add(pluginId);
					throw new PluginRevocationException(pluginId, exception);
				}
				contexts.remove(pluginId, context);
				invocationTracker.remove(pluginId);
				retainedFailures.remove(pluginId);
			}
		} finally {
			thread.setContextClassLoader(previousClassLoader);
		}
	}

	/**
	 * Reopens every admission gate a failed stop closed, so the plugin keeps serving. Failures are
	 * attached to the original exception instead of masking it, because the stop failure is what
	 * callers need to act on.
	 */
	private void restoreTrackers(String pluginId, RuntimeException failure) {
		try {
			if (!contributionRegistry.isActive(pluginId)) {
				contributionRegistry.restore(pluginId);
			}
		} catch (RuntimeException restoreFailure) {
			failure.addSuppressed(restoreFailure);
		}
		// Extension admission only reopens when the contributions really came back. Keeping it shut
		// otherwise avoids handing out requests that would immediately fail on their extension call,
		// and keeps isRestored() from claiming a half-restored plugin is healthy.
		if (!contributionRegistry.isActive(pluginId)) {
			return;
		}
		try {
			invocationTracker.restore(pluginId);
		} catch (RuntimeException restoreFailure) {
			failure.addSuppressed(restoreFailure);
		}
	}

	boolean retainsFailedPlugin(String pluginId) {
		return retainedFailures.contains(pluginId);
	}

	boolean isRestored(String pluginId) {
		AnnotationConfigApplicationContext context = contexts.get(pluginId);
		return retainedFailures.contains(pluginId) && context != null && context.isActive()
				&& contributionRegistry.isActive(pluginId) && invocationTracker.isActive(pluginId);
	}

	private boolean hasIncompleteRevocation(Throwable failure) {
		if (failure instanceof PluginRevocationException) {
			return true;
		}
		return failure.getCause() != null && hasIncompleteRevocation(failure.getCause());
	}

	<T> T getBean(String pluginId, Class<T> beanType) {
		AnnotationConfigApplicationContext context = contexts.get(pluginId);
		if (context == null) {
			throw new IllegalStateException("Spring context is not running for plugin " + pluginId);
		}
		return context.getBean(beanType);
	}
}