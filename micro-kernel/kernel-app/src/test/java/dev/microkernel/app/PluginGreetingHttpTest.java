package dev.microkernel.app;

import dev.microkernel.api.GreetingRequested;
import dev.microkernel.core.PlatformEventBus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import dev.microkernel.core.PluginRuntime;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(PluginGreetingHttpTest.TestSecurityUsers.class)
class PluginGreetingHttpTest {
	private static final Path PLUGINS_DIRECTORY = Path.of("build", "test-plugins").toAbsolutePath();

	@Autowired
	private RestTestClient restTestClient;

	@Autowired
	private PlatformEventBus eventBus;

	@Autowired
	private PluginRuntime pluginRuntime;

	@BeforeAll
	static void installSamplePlugin() throws IOException {
		Files.createDirectories(PLUGINS_DIRECTORY);
		Files.deleteIfExists(PLUGINS_DIRECTORY.resolve("disabled.txt"));
		Path pluginJar = Path.of(System.getProperty("sample.plugin.jar"));
		Files.copy(pluginJar, PLUGINS_DIRECTORY.resolve("sample-greeting-plugin.jar"),
				java.nio.file.StandardCopyOption.REPLACE_EXISTING);
	}

	@DynamicPropertySource
	static void pluginProperties(DynamicPropertyRegistry registry) {
		registry.add("platform.plugins.directory", PLUGINS_DIRECTORY::toString);
	}

	@Test
	void contributesExtensionRouteEventListenerAndJobThenRevokesRouteOnStop()
			throws InterruptedException, IOException {
		TransactionSynchronizationManager.initSynchronization();
		try {
			eventBus.publish(new GreetingRequested());
			assertEquals(0, eventCount());
			TransactionSynchronizationManager.getSynchronizations()
					.forEach(TransactionSynchronization::afterCommit);
		} finally {
			TransactionSynchronizationManager.clearSynchronization();
		}
		awaitEventCount(1);

		restTestClient.get()
				.uri("/api/greetings")
				.exchange()
				.expectStatus().isOk()
				.expectHeader().contentTypeCompatibleWith(APPLICATION_JSON)
				.expectBody().json("[\"Hello from a PF4J plugin\"]");

		awaitEventCount(2);

		restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/hello")
				.exchange()
				.expectStatus().isForbidden();

		restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/hello")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody(String.class).isEqualTo("Hello from a plugin route");

		restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/hello")
				.headers(headers -> headers.setBasicAuth("visitor", "secret"))
				.exchange()
				.expectStatus().isForbidden();

		restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/job-ran")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().json("{\"ran\":true}");

		restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/data-count")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().json("{\"count\":1}");

		restTestClient.get()
				.uri("/actuator/health")
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.status").isEqualTo("UP");

		restTestClient.get()
				.uri("/actuator/plugins")
				.exchange()
				.expectStatus().isUnauthorized();

		restTestClient.get()
				.uri("/actuator/plugins")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.total").isEqualTo(1)
				.jsonPath("$.started").isEqualTo(1)
				.jsonPath("$.plugins[0].id").isEqualTo("sample-greeting");

		restTestClient.get()
				.uri("/actuator/metrics/platform.plugins.started")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.measurements[0].value").isEqualTo(1.0);

		restTestClient.get()
				.uri("/actuator/metrics/platform.plugin.started?tag=plugin:sample-greeting")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.measurements[0].value").isEqualTo(1.0);

		restTestClient.get()
				.uri("/api/platform/ui-manifest")
				.exchange()
				.expectStatus().isOk()
				.expectBody().json("[]");

		restTestClient.get()
				.uri("/api/platform/ui-manifest")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$[0].pluginId").isEqualTo("sample-greeting");

		restTestClient.get()
				.uri("/plugins/sample-greeting/0.1.0-SNAPSHOT/assets/sample.js")
				.exchange()
				.expectStatus().isOk()
				.expectHeader().contentTypeCompatibleWith("text/javascript")
				.expectBody(String.class).value(body -> assertTrue(body.contains("Greetings plugin loaded")));

		pluginRuntime.stopPlugin("sample-greeting");

		restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/hello")
				.exchange()
				.expectStatus().isNotFound();

		restTestClient.get()
				.uri("/api/platform/plugins")
				.exchange()
				.expectStatus().isUnauthorized();

		restTestClient.get()
				.uri("/api/platform/plugins")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$[0].id").isEqualTo("sample-greeting");

		restTestClient.get()
				.uri("/api/platform/plugins/audit")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isOk();

		restTestClient.post()
				.uri("/api/platform/plugins/sample-greeting/start")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isOk();

		restTestClient.post()
				.uri("/api/platform/plugins/sample-greeting/stop")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isOk();

		LinkedMultiValueMap<String, Object> upgrade = new LinkedMultiValueMap<>();
		upgrade.add("archive", new FileSystemResource(System.getProperty("sample.plugin.jar")));
		restTestClient.post()
				.uri("/api/platform/plugins/sample-greeting/upgrade")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.contentType(MediaType.MULTIPART_FORM_DATA)
				.body(upgrade)
				.exchange()
				.expectStatus().isBadRequest();

		LinkedMultiValueMap<String, Object> upload = new LinkedMultiValueMap<>();
		upload.add("archive", new FileSystemResource(System.getProperty("sample.plugin.jar")));
		restTestClient.post()
				.uri("/api/platform/plugins")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.contentType(MediaType.MULTIPART_FORM_DATA)
				.body(upload)
				.exchange()
				.expectStatus().isEqualTo(409);

		restTestClient.get()
				.uri("/api/platform/plugins/audit")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$[0].actor").isEqualTo("admin");

		restTestClient.get()
				.uri("/api/platform/ui-manifest")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().json("[]");

		restTestClient.get()
				.uri("/plugins/sample-greeting/0.1.0-SNAPSHOT/assets/sample.js")
				.exchange()
				.expectStatus().isNotFound();

		restTestClient.delete()
				.uri("/api/platform/plugins/sample-greeting")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isNoContent();

		restTestClient.get()
				.uri("/api/platform/plugins")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody().json("[]");

		Path minimalPlugin = minimalPluginArchive("1.0.0");
		LinkedMultiValueMap<String, Object> newPluginUpload = new LinkedMultiValueMap<>();
		newPluginUpload.add("archive", new FileSystemResource(minimalPlugin));
		restTestClient.post()
				.uri("/api/platform/plugins")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.contentType(MediaType.MULTIPART_FORM_DATA)
				.body(newPluginUpload)
				.exchange()
				.expectStatus().isCreated()
				.expectBody().jsonPath("$.id").isEqualTo("temporary-plugin");

		Path upgradedPlugin = minimalPluginArchive("1.0.1");
		LinkedMultiValueMap<String, Object> upgradePluginUpload = new LinkedMultiValueMap<>();
		upgradePluginUpload.add("archive", new FileSystemResource(upgradedPlugin));
		restTestClient.post()
				.uri("/api/platform/plugins/temporary-plugin/upgrade")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.contentType(MediaType.MULTIPART_FORM_DATA)
				.body(upgradePluginUpload)
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.version").isEqualTo("1.0.1");

		restTestClient.delete()
				.uri("/api/platform/plugins/temporary-plugin")
				.headers(headers -> headers.setBasicAuth("admin", "secret"))
				.exchange()
				.expectStatus().isNoContent();
	}

	private Path minimalPluginArchive(String version) throws IOException {
		String pluginClassName = "dev/microkernel/plugins/greeting/SampleGreetingPlugin.class";
		Path sourceJar = Path.of(System.getProperty("sample.plugin.jar"));
		Path targetJar = Path.of("build", "temporary-plugin-" + version + ".jar").toAbsolutePath();
		Files.createDirectories(targetJar.getParent());
		Manifest manifest = new Manifest();
		Attributes attributes = manifest.getMainAttributes();
		attributes.putValue("Manifest-Version", "1.0");
		attributes.putValue("Plugin-Id", "temporary-plugin");
		attributes.putValue("Plugin-Version", version);
		attributes.putValue("Plugin-Provider", "Test");
		attributes.putValue("Plugin-Class", "dev.microkernel.plugins.greeting.SampleGreetingPlugin");
		attributes.putValue("Plugin-Requires", ">=0.1.0");
		try (JarFile source = new JarFile(sourceJar.toFile());
				JarOutputStream output = new JarOutputStream(Files.newOutputStream(targetJar), manifest)) {
			JarEntry entry = new JarEntry(pluginClassName);
			output.putNextEntry(entry);
			try (InputStream classBytes = source.getInputStream(source.getJarEntry(pluginClassName))) {
				classBytes.transferTo(output);
			}
			output.closeEntry();
		}
		return targetJar;
	}

	private void awaitEventCount(int expectedCount) throws InterruptedException {
		long deadline = System.nanoTime() + java.time.Duration.ofSeconds(2).toNanos();
		while (System.nanoTime() < deadline) {
			Integer eventCount = eventCount();
			if (eventCount != null && eventCount == expectedCount) {
				return;
			}
			Thread.sleep(10);
		}
		assertTrue(false, "Plugin event listener did not receive the published event in time");
	}

	private Integer eventCount() {
		return restTestClient.get()
				.uri("/api/plugins/sample-greeting/sample/events")
				.headers(headers -> headers.setBasicAuth("reader", "secret"))
				.exchange()
				.expectStatus().isOk()
				.expectBody(Integer.class).returnResult().getResponseBody();
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class TestSecurityUsers {
		@Bean
		UserDetailsService userDetailsService() {
			return new InMemoryUserDetailsManager(
					User.withUsername("reader").password("{noop}secret")
							.authorities("plugin:sample-greeting:greeting.read").build(),
					User.withUsername("visitor").password("{noop}secret")
							.authorities("profile.read").build(),
					User.withUsername("admin").password("{noop}secret")
							.authorities("ROLE_PLATFORM_ADMIN", "plugin:sample-greeting:greeting.read").build());
		}
	}
}