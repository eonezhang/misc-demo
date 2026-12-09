package dev.microkernel.app;

import dev.microkernel.api.GreetingRequested;
import dev.microkernel.api.PublicEndpoint;
import dev.microkernel.core.PlatformEventBus;
import dev.microkernel.core.PluginRuntime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(PluginGreetingRecoveryHttpTest.TestUsers.class)
public class PluginGreetingRecoveryHttpTest {
	private static final Path PLUGINS_DIRECTORY = Path.of("build", "recovery-test-plugins").toAbsolutePath();
	private static final CountDownLatch REQUEST_STARTED = new CountDownLatch(1);
	private static final CountDownLatch RELEASE_REQUEST = new CountDownLatch(1);

	@Autowired
	private RestTestClient restTestClient;

	@Autowired
	private PluginRuntime pluginRuntime;

	@Autowired
	private PlatformEventBus eventBus;

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) {
		registry.add("platform.plugins.directory", PLUGINS_DIRECTORY::toString);
		registry.add("platform.plugins.drain-timeout", () -> "100ms");
	}

	@BeforeAll
	static void preparePlugin() throws Exception {
		Files.createDirectories(PLUGINS_DIRECTORY);
		Files.deleteIfExists(PLUGINS_DIRECTORY.resolve("disabled.txt"));
		Files.copy(Path.of(System.getProperty("sample.plugin.jar")),
				PLUGINS_DIRECTORY.resolve("sample-greeting-plugin.jar"), StandardCopyOption.REPLACE_EXISTING);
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
			String name = dev.microkernel.plugins.greeting.BlockingRecoveryController.class.getName()
					.replace('.', '/') + ".class";
			output.putNextEntry(new JarEntry(name));
			try (var input = PluginGreetingRecoveryHttpTest.class.getClassLoader().getResourceAsStream(name)) {
				input.transferTo(output);
			}
			output.closeEntry();
		}
	}

	@AfterEach
	void releaseBlockedRequest() {
		RELEASE_REQUEST.countDown();
	}

	@Test
	void restoresAllPluginServicesAfterRequestDrainTimeout() throws Exception {
		if (pluginRuntime.plugin("sample-greeting").isEmpty()) {
			pluginRuntime.installPlugin(PLUGINS_DIRECTORY.resolve("sample-greeting-plugin.jar"));
		}
		long readyDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
		while (!restTestClient.get().uri("/api/plugins/sample-greeting/sample/hello")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange().returnResult(String.class).getStatus().is2xxSuccessful()
				&& System.nanoTime() < readyDeadline) {
			Thread.sleep(10);
		}
		restTestClient.get().uri("/api/plugins/sample-greeting/sample/hello")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange().expectStatus().isOk();

		CompletableFuture<Void> blockedRequest = CompletableFuture.runAsync(() -> restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/block")
				.exchange()
				.expectStatus().isOk());
		assertTrue(REQUEST_STARTED.await(2, TimeUnit.SECONDS));

		assertThrows(RuntimeException.class, () -> pluginRuntime.stopPlugin("sample-greeting"));
		assertEquals("FAILED", pluginRuntime.plugin("sample-greeting").orElseThrow().state());

		restTestClient.get()
				.uri("/api/greetings")
				.exchange()
				.expectStatus().isOk()
				.expectBody().json("[\"Hello from a PF4J plugin\"]");
		restTestClient.get()
				.uri("/api/platform/ui-manifest")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$[0].pluginId").isEqualTo("sample-greeting");
		restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/hello")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody(String.class).isEqualTo("Hello from a plugin route");
		restTestClient.get()
				.uri("/plugins/sample-greeting/0.1.0-SNAPSHOT/assets/sample.js")
				.exchange()
				.expectStatus().isOk();
		int events = eventCount();
		eventBus.publish(new GreetingRequested());
		awaitEventCount(events + 1);
		restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/job-ran")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().json("{\"ran\":true}");

		RELEASE_REQUEST.countDown();
		blockedRequest.get(2, TimeUnit.SECONDS);
		assertEquals("DISABLED", pluginRuntime.stopPlugin("sample-greeting").state());
		restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/hello")
				.exchange()
				.expectStatus().isNotFound();
		restTestClient.get()
				.uri("/plugins/sample-greeting/0.1.0-SNAPSHOT/assets/sample.js")
				.exchange()
				.expectStatus().isNotFound();
	}

	public static CountDownLatch requestStarted() {
		return REQUEST_STARTED;
	}

	public static CountDownLatch releaseRequest() {
		return RELEASE_REQUEST;
	}

	private int eventCount() {
		Integer count = restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/events")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody(Integer.class).returnResult().getResponseBody();
		return count == null ? -1 : count;
	}

	private void awaitEventCount(int expected) throws InterruptedException {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
		while (System.nanoTime() < deadline) {
			if (eventCount() == expected) {
				return;
			}
			Thread.sleep(10);
		}
		assertEquals(expected, eventCount());
	}

	static class TestUsers {
		@Bean
		UserDetailsService recoveryUsers() {
			return new InMemoryUserDetailsManager(User.withUsername("reader").password("{noop}secret")
					.authorities("plugin:sample-greeting:greeting.read").build());
		}
	}
}
