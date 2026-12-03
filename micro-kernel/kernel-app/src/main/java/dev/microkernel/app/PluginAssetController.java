package dev.microkernel.app;

import dev.microkernel.core.PluginRuntime;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/plugins")
public class PluginAssetController {
	private final PluginRuntime pluginRuntime;

	public PluginAssetController(PluginRuntime pluginRuntime) {
		this.pluginRuntime = pluginRuntime;
	}

	@GetMapping("/{pluginId}/{version}/assets/{*assetPath}")
	public ResponseEntity<byte[]> asset(@PathVariable String pluginId, @PathVariable String version,
			@PathVariable String assetPath) {
		String normalizedPath = assetPath.startsWith("/") ? assetPath.substring(1) : assetPath;
		return pluginRuntime.readPluginAsset(pluginId, version, normalizedPath)
				.map(content -> ResponseEntity.ok()
						.contentType(MediaTypeFactory.getMediaType(normalizedPath).orElse(MediaType.APPLICATION_OCTET_STREAM))
						.cacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable())
						.body(content))
				.orElseGet(() -> ResponseEntity.notFound().build());
	}
}