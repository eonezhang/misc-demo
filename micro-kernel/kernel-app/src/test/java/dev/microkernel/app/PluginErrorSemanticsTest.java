package dev.microkernel.app;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins down how plugin endpoint failures degrade, so the documented contract in
 * docs/design/runtime-contributions.md 2.6 cannot drift from behaviour without a failing test.
 *
 * <p>The observable rules:
 * <ul>
 * <li>An unhandled exception is converted by the host to the Spring Boot error body with
 * HTTP 500; message, exception and stack trace stay out of the payload.</li>
 * <li>A controller-local {@code @ExceptionHandler} still wins, exactly as in a normal
 * Spring MVC application.</li>
 * <li>A plugin-level {@code @ControllerAdvice} does NOT participate, because advice is
 * discovered from the host context only. The same exception degrades to the generic 500
 * body instead of being handled.</li>
 * <li>{@code ResponseStatusException} keeps its status code but its reason is dropped.</li>
 * </ul>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class PluginErrorSemanticsTest {
	private static final Path PLUGINS_DIRECTORY = Path.of("build", "error-semantics-plugins").toAbsolutePath();

	@Autowired
	private RestTestClient restTestClient;

	@BeforeAll
	static void preparePlugin() throws Exception {
		Files.createDirectories(PLUGINS_DIRECTORY);
		Files.deleteIfExists(PLUGINS_DIRECTORY.resolve("disabled.txt"));
		try (JarFile source = new JarFile(Path.of(System.getProperty("sample.plugin.jar")).toFile());
				JarOutputStream output = new JarOutputStream(Files.newOutputStream(
						PLUGINS_DIRECTORY.resolve("sample-greeting-plugin.jar")))) {
			var entries = source.entries();
			while (entries.hasMoreElements()) {
				JarEntry entry = entries.nextElement();
				output.putNextEntry(new JarEntry(entry.getName()));
				if (!entry.isDirectory()) {
					source.getInputStream(entry).transferTo(output);
				}
				output.closeEntry();
			}
			for (String name : new String[] {
					"dev/microkernel/plugins/greeting/ErrorSemanticsController.class",
					"dev/microkernel/plugins/greeting/ErrorSemanticsController$LocalProblem.class" }) {
				output.putNextEntry(new JarEntry(name));
				try (var input = PluginErrorSemanticsTest.class.getClassLoader().getResourceAsStream(name)) {
					input.transferTo(output);
				}
				output.closeEntry();
			}
		}
	}

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) {
		registry.add("platform.plugins.directory", PLUGINS_DIRECTORY::toString);
	}

	@Test
	void unhandledExceptionFallsBackToHostErrorBodyWithoutLeakingInternals() {
		String body = getBody("/api/plugins/sample-greeting/sample/unhandled", 500);
		assertTrue(body.contains("\"status\":500"), body);
		assertTrue(body.contains("\"error\":\"Internal Server Error\""), body);
		assertFalse(body.contains("secret-internal-detail"), body);
		assertFalse(body.contains("/home/secret/path"), body);
		assertFalse(body.contains("IllegalStateException"), body);
		assertFalse(body.contains("\"trace\""), body);
		assertFalse(body.contains("\"message\""), body);
	}

	@Test
	void controllerLocalExceptionHandlerStillApplies() {
		assertTrue(getBody("/api/plugins/sample-greeting/sample/handled-locally", 418)
				.startsWith("local-handler:"));
	}

	@Test
	void pluginLevelControllerAdviceIsNotRegistered() {
		String body = getBody("/api/plugins/sample-greeting/sample/advice-only", 500);
		assertTrue(body.contains("\"status\":500"), body);
		assertFalse(body.contains("advice-should-not-catch-me"), body);
	}

	@Test
	void responseStatusExceptionKeepsStatusButDropsReason() {
		String body = getBody("/api/plugins/sample-greeting/sample/response-status", 503);
		assertTrue(body.contains("\"status\":503"), body);
		assertFalse(body.contains("reason-must-not-leak"), body);
	}

	private String getBody(String path, int expectedStatus) {
		var result = restTestClient.get().uri(path).exchange().returnResult(String.class);
		int status = result.getStatus().value();
		if (status != expectedStatus) {
			throw new AssertionError("Expected " + expectedStatus + " for " + path + " but got " + status
					+ " body=" + result.getResponseBody());
		}
		String body = result.getResponseBody();
		return body == null ? "" : body;
	}
}