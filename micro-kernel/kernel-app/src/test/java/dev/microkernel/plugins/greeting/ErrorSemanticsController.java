package dev.microkernel.plugins.greeting;

import dev.microkernel.api.PublicEndpoint;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Test-only plugin controller that pins down the error-degradation contract for plugin
 * endpoints. Injected into the sample plugin jar by {@code PluginErrorSemanticsTest}.
 */
@RestController
public class ErrorSemanticsController {
	@GetMapping("/sample/unhandled")
	@PublicEndpoint
	public String unhandled() {
		throw new IllegalStateException("secret-internal-detail /home/secret/path");
	}

	@GetMapping("/sample/handled-locally")
	@PublicEndpoint
	public String handledLocally() {
		throw new LocalProblem("handled-locally");
	}

	@GetMapping("/sample/advice-only")
	@PublicEndpoint
	public String adviceOnly() {
		throw new IllegalArgumentException("advice-should-not-catch-me");
	}

	@GetMapping("/sample/response-status")
	@PublicEndpoint
	public String responseStatus() {
		throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "reason-must-not-leak");
	}

	@ExceptionHandler(LocalProblem.class)
	@ResponseStatus(HttpStatus.I_AM_A_TEAPOT)
	public String onLocalProblem(LocalProblem problem) {
		return "local-handler:" + problem.getMessage();
	}

	public static class LocalProblem extends RuntimeException {
		public LocalProblem(String message) {
			super(message);
		}
	}
}