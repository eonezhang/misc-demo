package dev.microkernel.app;

import dev.microkernel.api.PluginUiEntry;
import dev.microkernel.core.PluginPermissionRegistry;
import dev.microkernel.core.PluginUiRegistry;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/api/platform")
public class PluginUiManifestController {
	private final PluginUiRegistry uiRegistry;

	public PluginUiManifestController(PluginUiRegistry uiRegistry) {
		this.uiRegistry = uiRegistry;
	}

	@GetMapping("/ui-manifest")
	public Set<PluginUiEntry> manifest(Authentication authentication) {
		Set<String> authorities = authentication == null ? Set.of() : authentication.getAuthorities().stream()
				.map(authority -> authority.getAuthority())
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
		return Set.copyOf(uiRegistry.visibleTo(authorities));
	}
}