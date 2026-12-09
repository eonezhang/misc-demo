package dev.microkernel.core;

import dev.microkernel.api.GreetingExtension;
import org.pf4j.PluginState;
import org.pf4j.PluginWrapper;
import org.springframework.context.ApplicationContext;

import java.nio.file.Path;
import java.nio.file.InvalidPathException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Comparator;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class PluginRuntime implements AutoCloseable {
	private final PlatformPluginManager pluginManager;
	// Published under the lifecycle lock, then read lock-free by actuator and health probes.
	// Readers must not touch PF4J's own registries: AbstractPluginManager keeps them in plain
	// HashMaps, so concurrent traversal during a lifecycle change is unsafe. A probe must also
	// never wait behind a drain that can block for the whole stop timeout.
	private volatile Snapshot snapshot = Snapshot.empty();

	public PluginRuntime(Path pluginsDirectory, ApplicationContext parentContext) {
		pluginManager = new PlatformPluginManager(pluginsDirectory, parentContext);
	}

	PluginRuntime(Path pluginsDirectory, ApplicationContext parentContext, java.time.Duration drainTimeout) {
		pluginManager = new PlatformPluginManager(pluginsDirectory, parentContext, drainTimeout);
	}

	public synchronized void start() {
		try {
			pluginManager.loadPlugins();
			pluginManager.startPlugins();
		} finally {
			publishSnapshot();
		}
	}

	public List<GreetingExtension> greetingExtensions() {
		return pluginManager.getExtensions(GreetingExtension.class);
	}

	public <T, R> R invokeExtension(T extension, Function<T, R> invocation) {
		PluginWrapper plugin = pluginManager.whichPlugin(extension.getClass());
		if (plugin == null) {
			throw new IllegalArgumentException("Extension is not owned by a plugin");
		}
		if (plugin.getPluginState() != PluginState.STARTED && !pluginManager.isServing(plugin.getPluginId())) {
			throw new IllegalStateException("Plugin is not serving extensions: " + plugin.getPluginId());
		}
		try (var ignored = pluginManager.invocations().acquire(plugin.getPluginId())) {
			Thread thread = Thread.currentThread();
			ClassLoader previousClassLoader = thread.getContextClassLoader();
			thread.setContextClassLoader(extension.getClass().getClassLoader());
			try {
				return invocation.apply(extension);
			} finally {
				thread.setContextClassLoader(previousClassLoader);
			}
		}
	}

	public synchronized PluginInfo stopPlugin(String pluginId) {
		try {
			PluginWrapper plugin = pluginManager.getPlugin(pluginId);
			if (plugin != null && plugin.getPluginState() == PluginState.FAILED) {
				try {
					pluginManager.stopPlugin(plugin);
				} catch (org.pf4j.PluginRuntimeException exception) {
					throw lifecycleFailure(pluginId, exception);
				}
				if (pluginManager.retainsFailedPlugin(pluginId)) {
					throw lifecycleFailure(pluginId, plugin.getFailedException());
				}
			}
			if (!pluginManager.disablePlugin(pluginId)) {
				throw lifecycleFailure(pluginId, pluginManager.getPlugin(pluginId).getFailedException());
			}
			return pluginInfo(pluginManager.getPlugin(pluginId));
		} finally {
			publishSnapshot();
		}
	}

	public synchronized boolean unloadPlugin(String pluginId) {
		try {
			return pluginManager.unloadPlugin(pluginId);
		} finally {
			publishSnapshot();
		}
	}

	public synchronized PluginInfo startPlugin(String pluginId) {
		try {
			pluginManager.enablePlugin(pluginId);
			PluginState state = pluginManager.startPlugin(pluginId);
			if (state != PluginState.STARTED) {
				Throwable failure = pluginManager.getPlugin(pluginId).getFailedException();
				for (Throwable current = failure; current != null; current = current.getCause()) {
					if (current instanceof PluginMigrationCommittedException exception) {
						throw exception;
					}
					if (current instanceof PluginRevocationException exception) {
						throw exception;
					}
					if (current.getMessage() != null && current.getMessage().contains("Timed out waiting for extension")) {
						throw new IllegalStateException(current.getMessage(), failure);
					}
				}
				throw new IllegalStateException("Plugin did not start: " + pluginId + " (" + state + ")", failure);
			}
			return pluginInfo(pluginManager.getPlugin(pluginId));
		} finally {
			publishSnapshot();
		}
	}

	public synchronized PluginInfo installPlugin(Path pluginArchive) {
		try {
			String pluginId = pluginManager.loadPlugin(pluginArchive);
			return startPlugin(pluginId);
		} finally {
			publishSnapshot();
		}
	}

	public synchronized boolean uninstallPlugin(String pluginId) {
		try {
			return pluginManager.deletePlugin(pluginId);
		} finally {
			publishSnapshot();
		}
	}

	public List<PluginInfo> plugins() {
		return snapshot.ordered();
	}

	public Optional<PluginInfo> plugin(String pluginId) {
		return Optional.ofNullable(snapshot.byId().get(pluginId));
	}

	public synchronized Optional<Path> pluginArchive(String pluginId) {
		return Optional.ofNullable(pluginManager.getPlugin(pluginId)).map(PluginWrapper::getPluginPath);
	}

	public Optional<byte[]> readPluginAsset(String pluginId, String version, String assetPath) {
		if (assetPath == null || assetPath.isBlank() || assetPath.contains("\\") || assetPath.startsWith("/")) {
			return Optional.empty();
		}
		Path relativePath;
		try {
			relativePath = Path.of(assetPath);
		} catch (InvalidPathException exception) {
			return Optional.empty();
		}
		if (relativePath.isAbsolute() || relativePath.getNameCount() == 0) {
			return Optional.empty();
		}
		for (Path segment : relativePath) {
			if (segment.toString().equals("..") || segment.toString().equals(".")) {
				return Optional.empty();
			}
		}
		var plugin = pluginManager.getPlugin(pluginId);
		if (plugin == null
				|| (plugin.getPluginState() != PluginState.STARTED && !pluginManager.isServing(pluginId))
				|| !plugin.getDescriptor().getVersion().equals(version)) {
			return Optional.empty();
		}
		String resourceName = "assets/" + relativePath.toString().replace(java.io.File.separatorChar, '/');
		try (InputStream input = plugin.getPluginClassLoader().getResourceAsStream(resourceName)) {
			return input == null ? Optional.empty() : Optional.of(input.readAllBytes());
		} catch (IOException exception) {
			throw new java.io.UncheckedIOException("Unable to read plugin asset " + resourceName, exception);
		}
	}

	private void publishSnapshot() {
		List<PluginInfo> ordered = pluginManager.getPlugins().stream()
				.map(PluginRuntime::pluginInfo)
				.sorted(Comparator.comparing(PluginInfo::id))
				.toList();
		snapshot = new Snapshot(ordered,
				ordered.stream().collect(Collectors.toUnmodifiableMap(PluginInfo::id, Function.identity())));
	}

	private record Snapshot(List<PluginInfo> ordered, Map<String, PluginInfo> byId) {
		private static Snapshot empty() {
			return new Snapshot(List.of(), Map.of());
		}
	}

	private static IllegalStateException lifecycleFailure(String pluginId, Throwable failure) {
		for (Throwable current = failure; current != null; current = current.getCause()) {
			if (current instanceof PluginRevocationException exception) {
				return exception;
			}
			if (current instanceof PluginMigrationCommittedException exception) {
				return exception;
			}
		}
		return new IllegalStateException("Unable to stop plugin " + pluginId, failure);
	}

	private static PluginInfo pluginInfo(PluginWrapper plugin) {
		return new PluginInfo(plugin.getPluginId(), plugin.getDescriptor().getVersion(),
				plugin.getPluginState().toString(), plugin.getDescriptor().getPluginDescription(),
				plugin.getDescriptor().getRequires());
	}

	@Override
	public synchronized void close() {
		try {
			pluginManager.stopPlugins();
			pluginManager.unloadPlugins();
		} finally {
			publishSnapshot();
		}
	}
}