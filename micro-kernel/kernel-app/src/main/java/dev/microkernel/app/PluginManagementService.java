package dev.microkernel.app;

import dev.microkernel.core.PluginInfo;
import dev.microkernel.core.PluginMigrationCommittedException;
import dev.microkernel.core.PluginRuntime;
import dev.microkernel.core.PluginRevocationException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.jar.Attributes;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

@Service
public final class PluginManagementService {
	private static final long MAX_PLUGIN_BYTES = 64L * 1024 * 1024;
	private static final Pattern PLUGIN_ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{0,63}");
	private static final Pattern VERSION = Pattern.compile("[0-9]+\\.[0-9]+\\.[0-9]+(?:-[A-Za-z0-9.-]+)?");
	private final PluginRuntime pluginRuntime;
	private final PluginAuditLog auditLog;
	private final PluginMetrics pluginMetrics;
	private final Path pluginDirectory;
	private final Path stagingDirectory;
	private final Path backupsDirectory;

	public PluginManagementService(PluginRuntime pluginRuntime, PluginAuditLog auditLog, PluginMetrics pluginMetrics,
			org.springframework.core.env.Environment environment) {
		this.pluginRuntime = pluginRuntime;
		this.auditLog = auditLog;
		this.pluginMetrics = pluginMetrics;
		pluginDirectory = Path.of(environment.getProperty("platform.plugins.directory", "plugins")).toAbsolutePath();
		stagingDirectory = pluginDirectory.resolve(".staging");
		backupsDirectory = pluginDirectory.resolve(".backups");
	}

	public List<PluginInfo> plugins() {
		return pluginRuntime.plugins();
	}

	public synchronized PluginInfo install(MultipartFile upload, String actor) {
		StagedPlugin staged = stage(upload);
		Path destination = pluginDirectory.resolve(staged.id() + "-" + staged.version() + ".jar");
		try {
			if (pluginRuntime.plugin(staged.id()).isPresent() || Files.exists(destination)) {
				throw new IllegalStateException("Plugin id or archive already exists: " + staged.id());
			}
			move(staged.path(), destination);
			PluginInfo installed = pluginRuntime.installPlugin(destination);
			auditLog.record(actor, "install", installed.id(), installed.version(), "success; sha256=" + staged.sha256());
			pluginMetrics.record("install", installed.id(), "success");
			return installed;
		} catch (RuntimeException | IOException exception) {
			auditLog.record(actor, "install", staged.id(), staged.version(), "failed: " + exception.getClass().getSimpleName());
			pluginMetrics.record("install", staged.id(), "failure");
			try {
				Files.deleteIfExists(staged.path());
			} catch (IOException cleanupException) {
				exception.addSuppressed(cleanupException);
			}
			if (!pluginRuntime.plugin(staged.id()).isPresent()) {
				try {
					Files.deleteIfExists(destination);
				} catch (IOException cleanupException) {
					exception.addSuppressed(cleanupException);
				}
			}
			if (exception instanceof IllegalStateException stateException) {
				throw stateException;
			}
			throw new IllegalArgumentException(exception.getMessage(), exception);
		} finally {
			try {
				Files.deleteIfExists(staged.path());
			} catch (IOException ignored) {
			}
		}
	}

	public synchronized PluginInfo upgrade(String pluginId, MultipartFile upload, String actor) {
		StagedPlugin staged = stage(upload);
		Path oldArchive = pluginRuntime.pluginArchive(pluginId)
				.orElseThrow(() -> new IllegalArgumentException("Plugin is not installed: " + pluginId));
		if (!staged.id().equals(pluginId)) {
			deleteStaged(staged.path());
			throw new IllegalArgumentException("Upgrade archive plugin id does not match " + pluginId);
		}
		PluginInfo oldInfo = pluginRuntime.plugin(pluginId).orElseThrow();
		if (staged.version().equals(oldInfo.version())) {
			deleteStaged(staged.path());
			throw new IllegalArgumentException("Upgrade version must differ from the installed version");
		}
		Path backup = backupsDirectory.resolve(pluginId + "-" + oldInfo.version() + "-"
				+ UUID.randomUUID() + ".jar");
		Path destination = pluginDirectory.resolve(pluginId + "-" + staged.version() + ".jar");
		boolean oldMoved = false;
		boolean newMoved = false;
		try {
			Files.createDirectories(backupsDirectory);
			pluginRuntime.stopPlugin(pluginId);
			if (!pluginRuntime.unloadPlugin(pluginId)) {
				throw new IllegalStateException("Unable to unload old plugin version");
			}
			move(oldArchive, backup);
			oldMoved = true;
			move(staged.path(), destination);
			newMoved = true;
			PluginInfo upgraded = pluginRuntime.installPlugin(destination);
			auditLog.record(actor, "upgrade", pluginId, upgraded.version(), "success; sha256=" + staged.sha256());
			pluginMetrics.record("upgrade", pluginId, "success");
			deleteBackup(backup);
			return upgraded;
		} catch (RuntimeException | IOException exception) {
			auditLog.record(actor, "upgrade", pluginId, staged.version(), "failed: " + exception.getClass().getSimpleName());
			pluginMetrics.record("upgrade", pluginId, "failure");
			if (hasCause(exception, PluginMigrationCommittedException.class)) {
				auditLog.record(actor, "upgrade", pluginId, staged.version(),
						"failed after migration committed or commit state unknown; forward fix required");
				PluginMigrationCommittedException committed = findCause(exception,
						PluginMigrationCommittedException.class);
				throw new IllegalStateException(committed.getMessage(), exception);
			}
			if (hasCause(exception, PluginRevocationException.class)) {
				throw new IllegalStateException("Plugin upgrade rollback aborted; new version remains loaded/failed: "
						+ pluginId, exception);
			}
			try {
				if (pluginRuntime.plugin(pluginId).isPresent()
						&& (!pluginRuntime.unloadPlugin(pluginId) || pluginRuntime.plugin(pluginId).isPresent())) {
					IllegalStateException aborted = new IllegalStateException(
							"Plugin upgrade rollback aborted; new version remains loaded/failed: " + pluginId);
					exception.addSuppressed(aborted);
					throw aborted;
				}
				if (newMoved) {
					Files.deleteIfExists(destination);
				}
				if (oldMoved) {
					move(backup, oldArchive);
					pluginRuntime.installPlugin(oldArchive);
				}
			} catch (RuntimeException | IOException rollbackException) {
				exception.addSuppressed(rollbackException);
				if (rollbackException instanceof IllegalStateException stateException
						&& stateException.getSuppressed().length == 1
						&& stateException.getSuppressed()[0] == exception) {
					throw stateException;
				}
			}
			throw new IllegalStateException("Plugin upgrade failed and rollback was attempted", exception);
		} finally {
			deleteStaged(staged.path());
		}
	}

	public synchronized PluginInfo start(String pluginId, String actor) {
		PluginInfo info = pluginRuntime.startPlugin(pluginId);
		auditLog.record(actor, "start", pluginId, info.version(), "success");
		pluginMetrics.record("start", pluginId, "success");
		return info;
	}

	public synchronized PluginInfo stop(String pluginId, String actor) {
		PluginInfo info = pluginRuntime.stopPlugin(pluginId);
		auditLog.record(actor, "stop", pluginId, info.version(), "success");
		pluginMetrics.record("stop", pluginId, "success");
		return info;
	}

	public synchronized void uninstall(String pluginId, String actor) {
		PluginInfo info = pluginRuntime.plugin(pluginId)
				.orElseThrow(() -> new IllegalArgumentException("Plugin is not installed: " + pluginId));
		if (!pluginRuntime.uninstallPlugin(pluginId)) {
			throw new IllegalStateException("Unable to uninstall plugin " + pluginId);
		}
		auditLog.record(actor, "uninstall", pluginId, info.version(), "success");
		pluginMetrics.record("uninstall", pluginId, "success");
	}

	public List<PluginAuditEntry> audit(int limit) {
		return auditLog.recent(limit);
	}

	private boolean hasCause(Throwable failure, Class<? extends Throwable> type) {
		return findCause(failure, type) != null;
	}

	private <T extends Throwable> T findCause(Throwable failure, Class<T> type) {
		for (Throwable current = failure; current != null; current = current.getCause()) {
			if (type.isInstance(current)) {
				return type.cast(current);
			}
		}
		return null;
	}

	private StagedPlugin stage(MultipartFile upload) {
		if (upload == null || upload.isEmpty() || upload.getSize() > MAX_PLUGIN_BYTES) {
			throw new IllegalArgumentException("Plugin archive must be non-empty and no larger than 64 MiB");
		}
		Path staged = null;
		try {
			Files.createDirectories(stagingDirectory);
			staged = Files.createTempFile(stagingDirectory, "plugin-", ".jar");
			upload.transferTo(staged);
			if (Files.size(staged) > MAX_PLUGIN_BYTES) {
				Files.deleteIfExists(staged);
				throw new IllegalArgumentException("Plugin archive exceeds the 64 MiB limit");
			}
			validateEntries(staged);
			Attributes attributes;
			try (JarFile jar = new JarFile(staged.toFile())) {
				if (jar.getManifest() == null) {
					throw new IllegalArgumentException("Plugin archive has no manifest");
				}
				attributes = jar.getManifest().getMainAttributes();
			}
			String id = requiredAttribute(attributes, "Plugin-Id");
			String version = requiredAttribute(attributes, "Plugin-Version");
			requiredAttribute(attributes, "Plugin-Class");
			if (!PLUGIN_ID.matcher(id).matches() || !VERSION.matcher(version).matches()) {
				throw new IllegalArgumentException("Plugin id or version has an invalid format");
			}
			return new StagedPlugin(staged, id, version, sha256(staged));
		} catch (IOException | RuntimeException exception) {
			deleteStaged(staged);
			if (exception instanceof RuntimeException runtimeException) {
				throw runtimeException;
			}
			throw new IllegalArgumentException("Unable to inspect plugin archive", exception);
		}
	}

	private void validateEntries(Path archive) throws IOException {
		try (JarFile jar = new JarFile(archive.toFile())) {
			var entries = jar.entries();
			while (entries.hasMoreElements()) {
				String name = entries.nextElement().getName();
				if (name.startsWith("/") || name.contains("\\")
						|| Path.of(name).normalize().startsWith("..") || name.contains("../")) {
					throw new IllegalArgumentException("Plugin archive contains an unsafe entry path");
				}
			}
		}
	}

	private String requiredAttribute(Attributes attributes, String name) {
		String value = attributes.getValue(name);
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("Plugin manifest is missing " + name);
		}
		return value;
	}

	private String sha256(Path path) throws IOException {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			try (DigestInputStream input = new DigestInputStream(Files.newInputStream(path), digest)) {
				input.transferTo(java.io.OutputStream.nullOutputStream());
			}
			return HexFormat.of().formatHex(digest.digest());
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is not available", exception);
		}
	}

	private void deleteBackup(Path backup) {
		try {
			Files.deleteIfExists(backup);
		} catch (IOException exception) {
			org.slf4j.LoggerFactory.getLogger(PluginManagementService.class)
					.warn("Unable to delete retained plugin upgrade backup {}", backup, exception);
		}
	}

	private void move(Path source, Path target) throws IOException {
		try {
			Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException exception) {
			Files.move(source, target);
		}
	}

	private void deleteStaged(Path path) {
		try {
			Files.deleteIfExists(path);
		} catch (IOException ignored) {
		}
	}

	private record StagedPlugin(Path path, String id, String version, String sha256) {
	}
}