package cn.tripcrm.cms.server.support;

import cn.tripcrm.cms.server.CmsServerApplication;

import com.redis.testcontainers.RedisContainer;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 接缝一（主接缝）：真实应用上下文 + Testcontainers PostgreSQL/Redis + 真实 HTTP 客户端。
 * 断言只看状态码、响应体与可观察副作用（Redis 里的会话、库里的行）。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ExtendWith(MethodLevelIsolationExtension.class)
@ActiveProfiles("test")
public abstract class HttpApiSeamTest {

	protected static final String BOOTSTRAP_USERNAME = "platform-super-admin";
	protected static final String BOOTSTRAP_PASSWORD = "InitialPassword123";
	protected static final String ALLOWED_CORS_ORIGIN = "https://admin.example.test";
	protected static final String MULTIPART_BOUNDARY = "----cmsMediaBoundary";
	protected static final int HIKARI_MAX_POOL = 100;

	/** 媒体的本地存储根（工单 07）：测试用临时目录覆盖配置，上传仍走同一条 HTTP 路径。 */
	protected static final Path MEDIA_STORAGE_ROOT = createMediaStorageRoot();

	private static Path createMediaStorageRoot() {
		try {
			return Files.createTempDirectory("cms-media-test");
		} catch (IOException e) {
			throw new ExceptionInInitializerError(e);
		}
	}

	/** 每个测试使用唯一站点码，使存储目录在并行执行时互不重叠。 */
	protected static String uniqueSiteCode(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
	}

	// static final PostgreSQLContainer<?> POSTGRES =
	// 		new PostgreSQLContainer<>(DockerImageName.parse("postgres:17"));

	// static final GenericContainer<?> REDIS =
	// 		new GenericContainer<>(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379);

	// static {
	// 	POSTGRES.start();
	// 	REDIS.start();
	// }

	@DynamicPropertySource
	static void infrastructureProperties(DynamicPropertyRegistry registry) {
	// 	registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
	// 	registry.add("spring.datasource.username", POSTGRES::getUsername);
	// 	registry.add("spring.datasource.password", POSTGRES::getPassword);
	// 	registry.add("spring.data.redis.host", REDIS::getHost);
	// 	registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
		registry.add("cms.security.super-admin.username", () -> BOOTSTRAP_USERNAME);
		registry.add("cms.security.super-admin.password", () -> BOOTSTRAP_PASSWORD);
		registry.add("cms.security.cors.allowed-origins", () -> ALLOWED_CORS_ORIGIN);
		registry.add("cms.media.storage-root", () -> MEDIA_STORAGE_ROOT.toString());
		// 后台轮询在测试里关闭：预约发布由测试直接调用入口并拨动 Clock，不靠真实等待。
		registry.add("cms.publication.polling-enabled", () -> "false");
		registry.add("cms.search-submission.polling-enabled", () -> "false");
		registry.add("spring.datasource.hikari.maximum-pool-size", () -> HIKARI_MAX_POOL);
		registry.add("spring.datasource.hikari.connection-timeout", () -> Duration.ofSeconds(30).toMillis());
	}

	@LocalServerPort
	protected int port;

	@Autowired
	protected JdbcTemplate jdbc;

	protected void seedMembershipRole(long siteId, long accountId, String roleCode) {
		jdbc.update("""
				insert into rbac_membership_role (site_id, membership_id, role_id)
				select membership.site_id, membership.id, role.id
				from site_membership membership
				join rbac_role role on role.site_id = membership.site_id and role.code = ?
				where membership.site_id = ? and membership.staff_account_id = ?
				""", roleCode, siteId, accountId);
	}

	@Autowired 
	private PostgreSQLContainer postgreSQLContainer;

	@Autowired
	private RedisContainer redisContainer;

	private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);

	private final HttpClient http = HttpClient.newBuilder()
			.cookieHandler(cookies)
			.connectTimeout(Duration.ofSeconds(5))
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();

	protected HttpResponse<String> get(String path) throws IOException, InterruptedException {
		return getAt(origin(), path);
	}

	protected HttpResponse<String> getWithAcceptLanguage(String path, String acceptLanguage)
			throws IOException, InterruptedException {
		return send(HttpRequest.newBuilder(URI.create(origin() + path))
				.header("Accept-Language", acceptLanguage)
				.GET());
	}

	protected HttpResponse<String> getAt(String base, String path) throws IOException, InterruptedException {
		return send(HttpRequest.newBuilder(URI.create(base + path)).GET());
	}

	protected HttpResponse<String> getWithOrigin(String path, String requestOrigin)
			throws IOException, InterruptedException {
		return getAtWithOrigin(origin(), path, requestOrigin);
	}

	protected HttpResponse<String> getAtWithOrigin(String base, String path, String requestOrigin)
			throws IOException, InterruptedException {
		return send(HttpRequest.newBuilder(URI.create(base + path))
				.header("Origin", requestOrigin)
				.GET());
	}

	protected HttpResponse<String> postJson(String path, String json) throws IOException, InterruptedException {
		return postJsonAt(origin(), path, json);
	}

	protected HttpResponse<String> postJsonWithAcceptLanguage(String path, String json, String acceptLanguage)
			throws IOException, InterruptedException {
		return send(withCsrf(HttpRequest.newBuilder(URI.create(origin() + path))
				.header("Content-Type", "application/json")
				.header("Accept-Language", acceptLanguage)
				.header("Origin", origin())
				.POST(HttpRequest.BodyPublishers.ofString(json))));
	}

	protected HttpResponse<String> postJsonAt(String base, String path, String json)
			throws IOException, InterruptedException {
		return send(withCsrf(HttpRequest.newBuilder(URI.create(base + path))
				.header("Content-Type", "application/json")
				.header("Origin", base)
				.POST(HttpRequest.BodyPublishers.ofString(json))));
	}

	protected HttpResponse<String> patchJson(String path, String json) throws IOException, InterruptedException {
		return send(withCsrf(HttpRequest.newBuilder(URI.create(origin() + path))
				.header("Content-Type", "application/json")
				.header("Origin", origin())
				.method("PATCH", HttpRequest.BodyPublishers.ofString(json))));
	}

	protected HttpResponse<String> putJson(String path, String json) throws IOException, InterruptedException {
		return send(withCsrf(HttpRequest.newBuilder(URI.create(origin() + path))
				.header("Content-Type", "application/json")
				.header("Origin", origin())
				.PUT(HttpRequest.BodyPublishers.ofString(json))));
	}

	protected HttpResponse<String> delete(String path) throws IOException, InterruptedException {
		return send(withCsrf(HttpRequest.newBuilder(URI.create(origin() + path))
				.header("Origin", origin())
				.DELETE()));
	}

	/**
	 * multipart 上传：body 由调用方构造（小文件用 ofByteArray，大文件用 ofInputStream 流式），
	 * 这里统一补上 Content-Type、Origin 与 CSRF token，与 postJson 走同一条安全链。
	 */
	protected HttpResponse<String> postMultipart(String path, HttpRequest.BodyPublisher body)
			throws IOException, InterruptedException {
		return postMultipartAt(origin(), path, body);
	}

	/** 与 postMultipart 同构，但可指向嵌套启动的部署。 */
	protected HttpResponse<String> postMultipartAt(String base, String path, HttpRequest.BodyPublisher body)
			throws IOException, InterruptedException {
		return send(withCsrf(HttpRequest.newBuilder(URI.create(base + path))
				.header("Content-Type", "multipart/form-data; boundary=" + MULTIPART_BOUNDARY)
				.header("Origin", base)
				.POST(body)));
	}

	/** 故意不携带 CSRF token：只有这类请求才应该被拒绝。 */
	protected HttpResponse<String> postJsonWithoutCsrf(String path, String json)
			throws IOException, InterruptedException {
		return send(HttpRequest.newBuilder(URI.create(origin() + path))
				.header("Content-Type", "application/json")
				.header("Origin", origin())
				.POST(HttpRequest.BodyPublishers.ofString(json)));
	}

	protected HttpResponse<String> patchJsonWithoutCsrf(String path, String json)
			throws IOException, InterruptedException {
		return send(HttpRequest.newBuilder(URI.create(origin() + path))
				.header("Content-Type", "application/json")
				.header("Origin", origin())
				.method("PATCH", HttpRequest.BodyPublishers.ofString(json)));
	}

	protected HttpResponse<String> putJsonWithoutCsrf(String path, String json)
			throws IOException, InterruptedException {
		return send(HttpRequest.newBuilder(URI.create(origin() + path))
				.header("Content-Type", "application/json")
				.header("Origin", origin())
				.PUT(HttpRequest.BodyPublishers.ofString(json)));
	}

	protected HttpResponse<String> deleteWithoutCsrf(String path) throws IOException, InterruptedException {
		return send(HttpRequest.newBuilder(URI.create(origin() + path))
				.header("Origin", origin())
				.DELETE());
	}

	/** 跨源预检请求；base 允许指向嵌套启动的那个部署。 */
	protected HttpResponse<String> preflightAt(String base, String path, String requestOrigin, String requestMethod)
			throws IOException, InterruptedException {
		return send(HttpRequest.newBuilder(URI.create(base + path))
				.header("Origin", requestOrigin)
				.header("Access-Control-Request-Method", requestMethod)
				.header("Access-Control-Request-Headers", "content-type, x-xsrf-token")
				.method("OPTIONS", HttpRequest.BodyPublishers.noBody()));
	}

	private HttpRequest.Builder withCsrf(HttpRequest.Builder builder) {
		String token = csrfTokenValue();
		if (token != null && !token.isBlank()) {
			builder.header("X-XSRF-TOKEN", token);
		}
		return builder;
	}

	// 服务端在另一线程处理请求，ThreadLocal 不跨线程，隔离上下文需随请求头传递。
	private HttpResponse<String> send(HttpRequest.Builder builder) throws IOException, InterruptedException {
		return http.send(withIsolation(builder).build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpRequest.Builder withIsolation(HttpRequest.Builder builder) {
		String schema = TestIsolationContext.getSchema();
		if (schema != null) {
			builder.header(TestIsolationHeaderFilter.SCHEMA_HEADER, schema);
		}
		String redisNamespace = TestIsolationContext.getRedisNamespace();
		if (redisNamespace != null) {
			builder.header(TestIsolationHeaderFilter.REDIS_NAMESPACE_HEADER, redisNamespace);
		}
		return builder;
	}

	protected String csrfTokenValue() {
		return cookies.getCookieStore().getCookies().stream()
				.filter(cookie -> "XSRF-TOKEN".equals(cookie.getName()))
				.map(HttpCookie::getValue)
				.findFirst()
				.orElse(null);
	}

	protected String loginBody(String username, String password) {
		return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
	}

	/** 响应体按 JSON 对象读；空体或非 JSON 视为空对象，让断言落在字段上而不是文案上。 */
	protected Map<String, Object> jsonOf(HttpResponse<String> response) throws IOException {
		String body = response.body();
		if (body == null || body.isBlank() || !body.trim().startsWith("{")) {
			return Map.of();
		}
		return new ObjectMapper().readValue(body, new TypeReference<Map<String, Object>>() {
		});
	}

	/** 响应体按 JSON 数组读；空体或非数组视为空列表。 */
	protected List<Map<String, Object>> jsonArrayOf(HttpResponse<String> response) throws IOException {
		String body = response.body();
		if (body == null || body.isBlank() || !body.trim().startsWith("[")) {
			return List.of();
		}
		return new ObjectMapper().readValue(body, new TypeReference<List<Map<String, Object>>>() {
		});
	}

	@SuppressWarnings("unchecked")
	protected List<String> stringListOf(Map<String, Object> json, String field) {
		return (List<String>) json.get(field);
	}

	protected String origin() {
		return "http://localhost:" + port;
	}

	protected long redisTtlSeconds(String key) {
		String namespace = TestIsolationContext.getRedisNamespace();
		if (namespace != null && !namespace.isBlank() && !key.startsWith(namespace + ":")) {
			long ttl = RedisProbe.ttl(redisContainer.getHost(), redisContainer.getMappedPort(6379), namespace + ":" + key);
			if (ttl >= -1) {
				return ttl;
			}
		}
		return RedisProbe.ttl(redisContainer.getHost(), redisContainer.getMappedPort(6379), key);
	}

	protected List<String> redisKeysMatching(String pattern) {
		String namespace = TestIsolationContext.getRedisNamespace();
		if (namespace != null && !namespace.isBlank()) {
			List<String> prefixedKeys = RedisProbe.keys(redisContainer.getHost(), redisContainer.getMappedPort(6379),
					namespace + ":" + pattern);
			if (!prefixedKeys.isEmpty()) {
				return prefixedKeys.stream().map(k -> k.substring(namespace.length() + 1)).toList();
			}
		}
		return RedisProbe.keys(redisContainer.getHost(), redisContainer.getMappedPort(6379), pattern);
	}

	/** Spring Session 的 cookie 值是会话 id 的 Base64；比对 id 就是比对会话本身。 */
	protected String currentSessionId() {
		return new String(Base64.getDecoder().decode(sessionCookieValue()), StandardCharsets.UTF_8);
	}

	protected String redisSessionKeyForCookie() {
		return "cms:session:sessions:" + currentSessionId();
	}

	/** 嵌套启动的那个部署自己也在随机端口上服务，从这里取它的地址。 */
	protected String originOf(ConfigurableApplicationContext context) {
		int nestedPort = ((WebServerApplicationContext) context).getWebServer().getPort();
		return "http://localhost:" + nestedPort;
	}

	protected String sessionCookieValue() {
		return cookies.getCookieStore().getCookies().stream()
				.filter(cookie -> "SESSION".equals(cookie.getName()))
				.map(HttpCookie::getValue)
				.findFirst()
				.orElse(null);
	}

	/**
	 * Launches an additional application against the same containers, which is how a
	 * restart or a mis-configured deployment is observed without mocking anything.
	 */
	protected ConfigurableApplicationContext startAnotherApplication(String... overrides) {
		String schema = TestIsolationContext.getSchema();
		String jdbcUrl = postgreSQLContainer.getJdbcUrl();
		if (schema != null && !schema.isBlank()) {
			jdbcUrl = jdbcUrl + (jdbcUrl.contains("?") ? "&" : "?") + "currentSchema=" + schema;
		}
		Map<String, Object> properties = new LinkedHashMap<>(Map.ofEntries(
				Map.entry("server.port", 0),
				Map.entry("spring.datasource.url", jdbcUrl),
				Map.entry("spring.datasource.username", postgreSQLContainer.getUsername()),
				Map.entry("spring.datasource.password", postgreSQLContainer.getPassword()),
				Map.entry("spring.data.redis.host", redisContainer.getHost()),
				Map.entry("spring.data.redis.port", redisContainer.getMappedPort(6379)),
				Map.entry("cms.security.super-admin.username", BOOTSTRAP_USERNAME),
				Map.entry("cms.security.super-admin.password", BOOTSTRAP_PASSWORD),
				Map.entry("cms.security.cors.allowed-origins", ALLOWED_CORS_ORIGIN),
				Map.entry("cms.publication.polling-enabled", "false"),
				Map.entry("cms.search-submission.polling-enabled", "false")));
		if (schema != null && !schema.isBlank()) {
			properties.put("spring.flyway.schemas", schema);
			properties.put("spring.flyway.default-schema", schema);
		}
		for (String override : overrides) {
			int separator = override.indexOf('=');
			properties.put(override.substring(0, separator), override.substring(separator + 1));
		}
		// Command-line arguments outrank application.yml, which is how an operator's
		// environment variable reaches the nested deployment.
		String[] arguments = properties.entrySet().stream()
				.map(entry -> "--%s=%s".formatted(entry.getKey(), entry.getValue()))
				.toArray(String[]::new);
		return new SpringApplicationBuilder(CmsServerApplication.class)
				.web(WebApplicationType.SERVLET)
				.run(arguments);
	}
}
