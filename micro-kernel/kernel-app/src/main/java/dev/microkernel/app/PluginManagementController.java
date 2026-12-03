package dev.microkernel.app;

import dev.microkernel.core.PluginInfo;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/platform/plugins")
public class PluginManagementController {
	private final PluginManagementService managementService;

	public PluginManagementController(PluginManagementService managementService) {
		this.managementService = managementService;
	}

	@GetMapping
	public List<PluginInfo> plugins() {
		return managementService.plugins();
	}

	@GetMapping("/audit")
	public List<PluginAuditEntry> audit(@RequestParam(defaultValue = "100") int limit) {
		return managementService.audit(limit);
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<PluginInfo> install(@RequestParam("archive") MultipartFile archive,
			Authentication authentication) {
		try {
			return ResponseEntity.status(HttpStatus.CREATED)
					.body(managementService.install(archive, authentication.getName()));
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
		} catch (IllegalArgumentException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
		}
	}

	@PostMapping(path = "/{pluginId}/upgrade", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public PluginInfo upgrade(@PathVariable String pluginId, @RequestParam("archive") MultipartFile archive,
			Authentication authentication) {
		try {
			return managementService.upgrade(pluginId, archive, authentication.getName());
		} catch (IllegalArgumentException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
		}
	}

	@PostMapping("/{pluginId}/start")
	public PluginInfo start(@PathVariable String pluginId, Authentication authentication) {
		return invoke(() -> managementService.start(pluginId, authentication.getName()));
	}

	@PostMapping("/{pluginId}/stop")
	public PluginInfo stop(@PathVariable String pluginId, Authentication authentication) {
		return invoke(() -> managementService.stop(pluginId, authentication.getName()));
	}

	@DeleteMapping("/{pluginId}")
	public ResponseEntity<Void> uninstall(@PathVariable String pluginId, Authentication authentication) {
		try {
			managementService.uninstall(pluginId, authentication.getName());
			return ResponseEntity.noContent().build();
		} catch (IllegalArgumentException exception) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
		}
	}

	private <T> T invoke(ManagementOperation<T> operation) {
		try {
			return operation.run();
		} catch (IllegalArgumentException exception) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
		}
	}

	@FunctionalInterface
	private interface ManagementOperation<T> {
		T run();
	}
}