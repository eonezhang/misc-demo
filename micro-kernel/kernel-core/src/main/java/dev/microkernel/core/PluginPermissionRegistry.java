package dev.microkernel.core;

import dev.microkernel.api.PluginPermission;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.regex.Pattern;

public final class PluginPermissionRegistry {
	private static final Pattern CODE_PATTERN = Pattern.compile("[a-z][a-z0-9._-]{0,63}");
	private final ConcurrentMap<String, Map<String, PluginPermission>> permissions = new ConcurrentHashMap<>();

	public void register(String pluginId, Collection<PluginPermission> declaredPermissions) {
		Map<String, PluginPermission> byCode = new java.util.LinkedHashMap<>();
		for (PluginPermission permission : declaredPermissions) {
			if (!CODE_PATTERN.matcher(permission.code()).matches()) {
				throw new IllegalArgumentException("Invalid permission code: " + permission.code());
			}
			if (byCode.putIfAbsent(permission.code(), permission) != null) {
				throw new IllegalArgumentException("Duplicate permission code: " + permission.code());
			}
		}
		if (permissions.putIfAbsent(pluginId, Map.copyOf(byCode)) != null) {
			throw new IllegalStateException("Permissions already registered for plugin " + pluginId);
		}
	}

	public void unregister(String pluginId) {
		permissions.remove(pluginId);
	}

	public boolean isDeclared(String pluginId, String permissionCode) {
		return permissions.getOrDefault(pluginId, Map.of()).containsKey(permissionCode);
	}

	public static String authority(String pluginId, String permissionCode) {
		return "plugin:" + pluginId + ":" + permissionCode;
	}
}