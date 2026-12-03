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
import java.util.Optional;
import java.util.Comparator;

public final class PluginRuntime implements AutoCloseable {
	private final PlatformPluginManager pluginManager;

	public PluginRuntime(Path pluginsDirectory, ApplicationContext parentContext) {
		pluginManager = new PlatformPluginManager(pluginsDirectory, parentContext);
	}

	public void start() {
		pluginManager.loadPlugins();
		pluginManager.startPlugins();
	}

	public List<GreetingExtension> greetingExtensions() {
		return pluginManager.getExtensions(GreetingExtension.class);
	}

	public synchronized PluginInfo stopPlugin(String pluginId) {
		PluginWrapper plugin = pluginManager.getPlugin(pluginId);
		if (plugin != null && plugin.getPluginState() == PluginState.FAILED) {
			pluginManager.stopPlugin(plugin);
		}
		if (!pluginManager.disablePlugin(pluginId)) {
			throw new IllegalStateException("Unable to disable plugin " + pluginId);
		}
		return pluginInfo(pluginManager.getPlugin(pluginId));
	}

	public synchronized boolean unloadPlugin(String pluginId) {
		return pluginManager.unloadPlugin(pluginId);
	}

	public synchronized PluginInfo startPlugin(String pluginId) {
		pluginManager.enablePlugin(pluginId);
		PluginState state = pluginManager.startPlugin(pluginId);
		if (state != PluginState.STARTED) {
			Throwable failure = pluginManager.getPlugin(pluginId).getFailedException();
			if (failure instanceof PluginMigrationCommittedException exception) {
				throw exception;
			}
			throw new IllegalStateException("Plugin did not start: " + pluginId + " (" + state + ")");
		}
		return pluginInfo(pluginManager.getPlugin(pluginId));
	}

	public synchronized PluginInfo installPlugin(Path pluginArchive) {
		String pluginId = pluginManager.loadPlugin(pluginArchive);
		return startPlugin(pluginId);
	}

	public synchronized boolean uninstallPlugin(String pluginId) {
		return pluginManager.deletePlugin(pluginId);
	}

	public synchronized List<PluginInfo> plugins() {
		return pluginManager.getPlugins().stream()
				.map(PluginRuntime::pluginInfo)
				.sorted(Comparator.comparing(PluginInfo::id))
				.toList();
	}

	public synchronized Optional<PluginInfo> plugin(String pluginId) {
		PluginWrapper plugin = pluginManager.getPlugin(pluginId);
		return Optional.ofNullable(plugin).map(PluginRuntime::pluginInfo);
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
		if (plugin == null || plugin.getPluginState() != PluginState.STARTED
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

	private static PluginInfo pluginInfo(PluginWrapper plugin) {
		return new PluginInfo(plugin.getPluginId(), plugin.getDescriptor().getVersion(),
				plugin.getPluginState().toString(), plugin.getDescriptor().getPluginDescription(),
				plugin.getDescriptor().getRequires());
	}

	@Override
	public void close() {
		pluginManager.stopPlugins();
		pluginManager.unloadPlugins();
	}
}