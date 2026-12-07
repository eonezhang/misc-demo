package cn.tripcrm.cms.server.wechat;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import cn.tripcrm.cms.server.wechat.application.job.WechatPublicationStatusPoller;
import cn.tripcrm.cms.server.wechat.application.job.WechatSyncDispatcher;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

/** 公众号端点的 HTTP 主接缝：鉴权、CSRF、参数校验、版本冲突，以及带 stub 公众号的导入全链路。 */
class WechatApiTest extends HttpApiSeamTest {

	private static final String MEMBER_PASSWORD = "MemberPassword123";
	private static final String IMPORT_SITE = "wx-import-site";
	private static final String MEDIA_ID = "MEDIA-00000001";
	// 必须落在系统临时端口范围（/proc/sys/net/ipv4/ip_local_port_range）之外，
	// 否则并行测试的出站连接可能瞬时占用该端口，导致 stub 绑定随机失败。
	private static final int STUB_PORT = 28081;
	private static final HttpServer SERVER;
	private static final byte[] PNG;
	/** 公众号草稿列表里的 update_time；测试可推进它来模拟公众号后台被修改。 */
	private static final AtomicLong DRAFT_UPDATE_TIME = new AtomicLong(1764000000L);

	static {
		try {
			BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
			Graphics2D graphics = image.createGraphics();
			graphics.setColor(Color.RED);
			graphics.fillRect(0, 0, 8, 8);
			graphics.dispose();
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			ImageIO.write(image, "png", bytes);
			PNG = bytes.toByteArray();

			SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", STUB_PORT), 0);
			SERVER.createContext("/cgi-bin/stable_token", exchange -> respondJson(exchange,
					"{\"errcode\":0,\"access_token\":\"TOKEN\"}"));
			SERVER.createContext("/cgi-bin/draft/add", exchange -> respondJson(exchange,
					"{\"errcode\":0,\"media_id\":\"MEDIA-00000001\"}"));
			SERVER.createContext("/cgi-bin/draft/update", exchange -> respondJson(exchange,
					"{\"errcode\":0}"));
			SERVER.createContext("/cgi-bin/material/add_material", exchange -> respondJson(exchange,
					"{\"errcode\":0,\"media_id\":\"COVER-00000001\"}"));
			SERVER.createContext("/cgi-bin/draft/batchget", exchange -> respondJson(exchange,
					"""
							{"errcode":0,"total_count":1,"item_count":1,"item":[
							  {"media_id":"MEDIA-00000001","update_time":%d,
							   "content":{"news_item":[{"title":"导入标题","author":"公众号作者",
							     "digest":"导入摘要","thumb_url":"%s/image.png"}]}}]}
							""".formatted(DRAFT_UPDATE_TIME.get(), baseUrl())));
			SERVER.createContext("/cgi-bin/draft/get", exchange -> respondJson(exchange,
					"""
							{"errcode":0,"news_item":[{"title":"导入标题","author":"公众号作者",
							  "digest":"导入摘要","thumb_url":"%s/image.png",
							  "content_source_url":"https://mp.weixin.qq.com/s/demo",
							  "content":"<p>正文段落</p><img data-src=\\"%s/image.png\\" alt=\\"配图\\">"}]}
							""".formatted(baseUrl(), baseUrl())));
			SERVER.createContext("/image.png", exchange -> {
				exchange.getResponseHeaders().add("Content-Type", "image/png");
				exchange.sendResponseHeaders(200, PNG.length);
				exchange.getResponseBody().write(PNG);
				exchange.close();
			});
			SERVER.createContext("/cgi-bin/freepublish/get", exchange -> {
				String request = new String(exchange.getRequestBody().readAllBytes(),
						StandardCharsets.UTF_8);
				if (request.contains("PUB-DOWN")) {
					respondJson(exchange, "{\"errcode\":40001,\"errmsg\":\"token invalid\"}");
				} else if (request.contains("PUB-OK")) {
					respondJson(exchange, """
							{"errcode":0,"publish_id":"PUB-OK","publish_status":0,
							 "article_id":"ARTICLE-OK",
							 "article_detail":{"item":[{"article_url":"https://mp.weixin.qq.com/s/ok"}]}}
							""");
				} else {
					respondJson(exchange, "{\"errcode\":0,\"publish_id\":\"PUB-REJECT\","
							+ "\"publish_status\":4}");
				}
			});
			SERVER.start();
		} catch (IOException failure) {
			throw new ExceptionInInitializerError(failure);
		}
	}

	@Autowired
	private PasswordHasher passwordHasher;

	@Autowired
	private WechatSyncDispatcher dispatcher;

	@Autowired
	private WechatPublicationStatusPoller publicationStatusPoller;

	private final ObjectMapper json = new ObjectMapper();

	@Test
	void accountSettingsAreVersionedAndValidated() throws Exception {
		String site = uniqueSiteCode("wx-account");
		createSite(site);
		addMember(site, "wx-admin", "ADMIN");
		login("wx-admin");

		HttpResponse<String> initial = get("/api/admin/sites/" + site + "/wechat/account");
		assertThat(initial.statusCode()).isEqualTo(200);
		Map<String, Object> body = jsonOf(initial);
		assertThat(body).containsEntry("siteCode", site)
				.containsEntry("configured", false)
				.containsEntry("enabled", true)
				.containsEntry("version", 0)
				.containsEntry("publishRemaining", 4);

		String invalid = json(Map.of("expectedVersion", 0, "enabled", true, "defaultAuthor", "编辑部",
				"commentEnabled", false, "onlyFansCanComment", true));
		HttpResponse<String> rejected = putJson("/api/admin/sites/" + site + "/wechat/account/settings", invalid);
		assertThat(rejected.statusCode()).isEqualTo(400);
		Map<String, Object> problem = jsonOf(rejected);
		assertThat(problem).containsEntry("code", "INVALID_WECHAT_REQUEST");
		assertThat(problem.get("errors").toString()).contains("onlyFansCanComment");

		String valid = json(Map.of("expectedVersion", 0, "enabled", true, "defaultAuthor", "编辑部",
				"commentEnabled", true, "onlyFansCanComment", false));
		HttpResponse<String> updated = putJson("/api/admin/sites/" + site + "/wechat/account/settings", valid);
		assertThat(updated.statusCode()).isEqualTo(200);
		assertThat(jsonOf(updated)).containsEntry("version", 1).containsEntry("defaultAuthor", "编辑部");

		HttpResponse<String> stale = putJson("/api/admin/sites/" + site + "/wechat/account/settings", valid);
		assertThat(stale.statusCode()).isEqualTo(409);
		assertThat(jsonOf(stale)).containsEntry("code", "WECHAT_SETTINGS_VERSION_CONFLICT");
	}

	@Test
	void syncEndpointsEnforceValidationMembershipAndCsrf() throws Exception {
		String site = uniqueSiteCode("wx-sync");
		createSite(site);
		addMember(site, "wx-editor", "EDITOR");
		login("wx-editor");

		String path = "/api/admin/sites/" + site + "/articles/99999/wechat/draft-syncs";
		HttpResponse<String> missingVersion = postJson(path, json(Map.of("coverMediaId", 1)));
		assertThat(missingVersion.statusCode()).isEqualTo(400);
		assertThat(jsonOf(missingVersion)).containsEntry("code", "INVALID_WECHAT_REQUEST");

		HttpResponse<String> unconfigured = postJson(path, json(Map.of("expectedVersion", 1)));
		assertThat(unconfigured.statusCode()).isEqualTo(409);
		assertThat(jsonOf(unconfigured)).containsEntry("code", "WECHAT_ACCOUNT_NOT_CONFIGURED");

		HttpResponse<String> noCsrf = postJsonWithoutCsrf(path, json(Map.of("expectedVersion", 1)));
		assertThat(noCsrf.statusCode()).isEqualTo(403);

		HttpResponse<String> badOperation = get("/api/admin/sites/" + site
				+ "/wechat/jobs?operation=BOGUS");
		assertThat(badOperation.statusCode()).isEqualTo(400);

		String otherSite = uniqueSiteCode("wx-other");
		createSite(otherSite);
		addMember(otherSite, "wx-other-editor", "EDITOR");
		login("wx-other-editor");
		HttpResponse<String> nonMember = postJson(path, json(Map.of("expectedVersion", 1)));
		assertThat(nonMember.statusCode()).isEqualTo(404);
		assertThat(jsonOf(nonMember)).containsEntry("code", "SITE_NOT_FOUND");
	}

	@Test
	void verificationReportsMissingDeploymentCredentials() throws Exception {
		String site = uniqueSiteCode("wx-verify");
		createSite(site);
		addMember(site, "wx-admin", "ADMIN");
		login("wx-admin");

		HttpResponse<String> verification = postJson(
				"/api/admin/sites/" + site + "/wechat/account/verifications", "{}");
		assertThat(verification.statusCode()).isEqualTo(409);
		assertThat(jsonOf(verification)).containsEntry("code", "WECHAT_ACCOUNT_NOT_CONFIGURED");
	}

	@Test
	void importsRemoteDraftIntoCmsDraftWithLocalizedImages() throws Exception {
		createSite(IMPORT_SITE);
		addMember(IMPORT_SITE, "wx-importer", "EDITOR");
		login("wx-importer");

		HttpResponse<String> listed = get("/api/admin/sites/" + IMPORT_SITE
				+ "/wechat/remote-articles?source=DRAFT");
		assertThat(listed.statusCode()).isEqualTo(200);
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> items = (List<Map<String, Object>>) jsonOf(listed).get("items");
		assertThat(items).hasSize(1);
		assertThat(items.get(0)).containsEntry("sourceId", MEDIA_ID)
				.containsEntry("title", "导入标题")
				.containsEntry("imported", false);

		HttpResponse<String> detail = get("/api/admin/sites/" + IMPORT_SITE
				+ "/wechat/remote-articles/DRAFT/" + MEDIA_ID);
		assertThat(detail.statusCode()).isEqualTo(200);
		assertThat(jsonOf(detail).get("contentPreview").toString()).contains("正文段落");

		HttpResponse<String> started = postJson("/api/admin/sites/" + IMPORT_SITE + "/wechat/imports",
				"{\"source\":\"DRAFT\",\"sourceId\":\"" + MEDIA_ID + "\",\"slug\":\"imported-post\"}");
		assertThat(started.statusCode()).isEqualTo(202);
		long jobId = ((Number) jsonOf(started).get("jobId")).longValue();

		assertThat(dispatcher.dispatchDue()).isGreaterThanOrEqualTo(1);
		Map<String, Object> job = jsonOf(get("/api/admin/sites/" + IMPORT_SITE + "/wechat/jobs/" + jobId));
		assertThat(job).containsEntry("state", "SUCCEEDED");
		long articleId = ((Number) job.get("importedArticleId")).longValue();

		Map<String, Object> article = jsonOf(get("/api/admin/sites/" + IMPORT_SITE + "/articles/" + articleId));
		assertThat(article).containsEntry("title", "导入标题")
				.containsEntry("reviewState", "DRAFT")
				.containsEntry("accessPolicy", "FREE");
		assertThat(article.get("bodyHtml").toString()).contains("media://");

		Map<String, Object> after = jsonOf(get("/api/admin/sites/" + IMPORT_SITE
				+ "/wechat/remote-articles?source=DRAFT"));
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> afterItems = (List<Map<String, Object>>) after.get("items");
		assertThat(afterItems.get(0)).containsEntry("imported", true);

		HttpResponse<String> duplicate = postJson("/api/admin/sites/" + IMPORT_SITE + "/wechat/imports",
				"{\"source\":\"DRAFT\",\"sourceId\":\"" + MEDIA_ID + "\"}");
		assertThat(duplicate.statusCode()).isEqualTo(409);
		assertThat(jsonOf(duplicate)).containsEntry("code", "WECHAT_ALREADY_IMPORTED");
	}

	@Test
	void pollsPendingPublicationAndBackfillsFinalStatus() throws Exception {
		createSite(IMPORT_SITE);
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, IMPORT_SITE);
		insertPublishing(siteId, 9001L, "PUB-OK");
		insertPublishing(siteId, 9002L, "PUB-REJECT");

		assertThat(publicationStatusPoller.pollDue()).isGreaterThanOrEqualTo(2);

		Map<String, Object> published = jdbc.queryForMap("select publish_status, remote_article_id,"
				+ " remote_url, publish_checked_at from wechat_article_link where article_id = 9001");
		assertThat(published).containsEntry("publish_status", "PUBLISHED")
				.containsEntry("remote_article_id", "ARTICLE-OK")
				.containsEntry("remote_url", "https://mp.weixin.qq.com/s/ok");
		assertThat(published.get("publish_checked_at")).isNotNull();

		Map<String, Object> rejected = jdbc.queryForMap("select publish_status, remote_article_id"
				+ " from wechat_article_link where article_id = 9002");
		assertThat(rejected).containsEntry("publish_status", "PLATFORM_REVIEW_REJECTED");
		assertThat(rejected.get("remote_article_id")).isNull();

		assertThat(publicationStatusPoller.pollDue()).isZero();
	}

	@Test
	void remoteDraftEditsRequireExplicitConfirmationBeforeOverwrite() throws Exception {
		DRAFT_UPDATE_TIME.set(1764000000L);
		String site = IMPORT_SITE;
		createSite(site);
		addMember(site, "wx-sync-admin", "ADMIN");
		addMember(site, "wx-sync-editor", "EDITOR");
		addMember(site, "wx-sync-auditor", "AUDITOR");

		login("wx-sync-admin");
		HttpResponse<String> settings = putJson("/api/admin/sites/" + site + "/wechat/account/settings",
				json(Map.of("expectedVersion", 0, "enabled", true, "defaultAuthor", "编辑部",
						"commentEnabled", false, "onlyFansCanComment", false)));
		assertThat(settings.statusCode()).isEqualTo(200);
		HttpResponse<String> columnCreated = postJson("/api/admin/sites/" + site + "/columns",
				json(Map.of("code", "sync", "name", "同步栏目", "sortOrder", 10)));
		assertThat(columnCreated.statusCode()).isEqualTo(201);
		long columnId = ((Number) jsonOf(columnCreated).get("id")).longValue();

		HttpResponse<String> uploaded = postMultipart("/api/admin/sites/" + site + "/media",
				HttpRequest.BodyPublishers.ofByteArray(multipartCover(PNG)));
		assertThat(uploaded.statusCode()).isEqualTo(201);
		long coverId = ((Number) jsonOf(uploaded).get("id")).longValue();

		Map<String, Object> article = new LinkedHashMap<>();
		article.put("title", "公众号同步稿");
		article.put("slug", "wechat-sync-post");
		article.put("summary", "用于验证草稿修改检测");
		article.put("columnId", columnId);
		article.put("bodyMarkdown", "正文段落");
		article.put("coverMediaId", coverId);
		article.put("accessPolicy", "FREE");
		login("wx-sync-editor");
		HttpResponse<String> created = postJson("/api/admin/sites/" + site + "/articles", json(article));
		assertThat(created.statusCode()).isEqualTo(201);
		long articleId = ((Number) jsonOf(created).get("id")).longValue();
		String articlePath = "/api/admin/sites/" + site + "/articles/" + articleId;
		assertThat(postJson(articlePath + "/submission", json(Map.of("expectedVersion", 1))).statusCode())
				.isEqualTo(200);
		login("wx-sync-auditor");
		assertThat(postJson(articlePath + "/reviews",
				json(Map.of("expectedVersion", 2, "decision", "APPROVE"))).statusCode()).isEqualTo(200);

		login("wx-sync-editor");
		String syncPath = articlePath + "/wechat/draft-syncs";
		long firstJob = startDraftSync(syncPath, "{\"expectedVersion\":3}");
		assertThat(dispatcher.dispatchDue()).isGreaterThanOrEqualTo(1);
		assertThat(jobState(site, firstJob)).isEqualTo("SUCCEEDED");
		assertThat(remoteUpdatedAt(articleId)).isEqualTo(Instant.ofEpochSecond(1764000000L));

		DRAFT_UPDATE_TIME.set(1764000100L);
		long blockedJob = startDraftSync(syncPath, "{\"expectedVersion\":3}");
		assertThat(dispatcher.dispatchDue()).isGreaterThanOrEqualTo(1);
		Map<String, Object> blocked = jsonOf(get("/api/admin/sites/" + site + "/wechat/jobs/" + blockedJob));
		assertThat(blocked).containsEntry("state", "FAILED")
				.containsEntry("errorCode", "WECHAT_REMOTE_DRAFT_MODIFIED");
		assertThat(remoteUpdatedAt(articleId)).isEqualTo(Instant.ofEpochSecond(1764000000L));

		String retryPath = "/api/admin/sites/" + site + "/wechat/jobs/" + blockedJob + "/retries";
		long unconfirmedRetry = startDraftSync(retryPath, "{\"confirmUnknownResult\":false}");
		assertThat(dispatcher.dispatchDue()).isGreaterThanOrEqualTo(1);
		assertThat(jobState(site, unconfirmedRetry)).isEqualTo("FAILED");
		assertThat(remoteUpdatedAt(articleId)).isEqualTo(Instant.ofEpochSecond(1764000000L));

		long confirmedRetry = startDraftSync(retryPath,
				"{\"confirmUnknownResult\":false,\"confirmOverwriteRemote\":true}");
		assertThat(dispatcher.dispatchDue()).isGreaterThanOrEqualTo(1);
		assertThat(jobState(site, confirmedRetry)).isEqualTo("SUCCEEDED");
		assertThat(remoteUpdatedAt(articleId)).isEqualTo(Instant.ofEpochSecond(1764000100L));
		assertThat(jdbc.queryForObject("select confirm_overwrite_remote from wechat_sync_job where id = ?",
				Boolean.class, confirmedRetry)).isTrue();
	}

	private long startDraftSync(String path, String body) throws IOException, InterruptedException {
		HttpResponse<String> response = postJson(path, body);
		assertThat(response.statusCode()).isEqualTo(202);
		return ((Number) jsonOf(response).get("jobId")).longValue();
	}

	private String jobState(String site, long jobId) throws IOException, InterruptedException {
		Map<String, Object> job = jsonOf(get("/api/admin/sites/" + site + "/wechat/jobs/" + jobId));
		return (String) job.get("state");
	}

	private Instant remoteUpdatedAt(long articleId) {
		java.sql.Timestamp value = jdbc.queryForObject(
				"select remote_updated_at from wechat_article_link where article_id = ?",
				java.sql.Timestamp.class, articleId);
		return value == null ? null : value.toInstant();
	}

	private static byte[] multipartCover(byte[] png) {
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		writeAscii(body, "--" + MULTIPART_BOUNDARY + "\r\n");
		writeAscii(body, "Content-Disposition: form-data; name=\"file\"; filename=\"cover.png\"\r\n");
		writeAscii(body, "Content-Type: image/png\r\n\r\n");
		body.writeBytes(png);
		writeAscii(body, "\r\n--" + MULTIPART_BOUNDARY + "--\r\n");
		return body.toByteArray();
	}

	private static void writeAscii(ByteArrayOutputStream output, String value) {
		output.writeBytes(value.getBytes(StandardCharsets.US_ASCII));
	}

	@Test
	void publicationCheckFailureKeepsPublishingAndAdvancesCheckedAt() throws Exception {
		createSite(IMPORT_SITE);
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, IMPORT_SITE);
		insertPublishing(siteId, 9003L, "PUB-DOWN");

		assertThat(publicationStatusPoller.pollDue()).isZero();

		Map<String, Object> row = jdbc.queryForMap("select publish_status, publish_checked_at"
				+ " from wechat_article_link where article_id = 9003");
		assertThat(row).containsEntry("publish_status", "PUBLISHING");
		assertThat(row.get("publish_checked_at")).isNotNull();
		assertThat(publicationStatusPoller.pollDue()).isZero();
	}

	@Test
	void unknownJobRetryRequiresExplicitConfirmation() throws Exception {
		String site = uniqueSiteCode("wx-retry");
		createSite(site);
		addMember(site, "wx-retry-editor", "EDITOR");
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, site);
		Long actorId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				"wx-retry-editor");
		String dedupeKey = "article:9100:SYNC_DRAFT";
		jdbc.update("""
				insert into wechat_sync_job (
					site_id, article_id, operation, dedupe_key, state, next_attempt_at, created_by,
					created_at, error_code
				) values (?, 9100, 'SYNC_DRAFT', ?, 'UNKNOWN', now(), ?, now(), 'WECHAT_UPSTREAM_TIMEOUT')
				""", siteId, dedupeKey, actorId);
		Long jobId = jdbc.queryForObject("select id from wechat_sync_job where dedupe_key = ?", Long.class,
				dedupeKey);

		login("wx-retry-editor");
		String path = "/api/admin/sites/" + site + "/wechat/jobs/" + jobId + "/retries";
		HttpResponse<String> refused = postJson(path, "{\"confirmUnknownResult\":false}");
		assertThat(refused.statusCode()).isEqualTo(409);
		assertThat(jsonOf(refused)).containsEntry("code", "WECHAT_UNKNOWN_RESULT_CONFIRMATION_REQUIRED");

		// 新字段缺省时按未确认处理，旧客户端仍能用只带 confirmUnknownResult 的请求体重试。
		HttpResponse<String> accepted = postJson(path, "{\"confirmUnknownResult\":true}");
		assertThat(accepted.statusCode()).isEqualTo(202);
		Map<String, Object> retried = jsonOf(accepted);
		assertThat(retried).containsEntry("state", "PENDING");
		assertThat(((Number) retried.get("retryOfJobId")).longValue()).isEqualTo(jobId);
	}

	@Test
	void accountSettingsAndImportsEnforcePermissions() throws Exception {
		String site = uniqueSiteCode("wx-perm");
		createSite(site);
		addMember(site, "wx-perm-editor", "EDITOR");
		addMember(site, "wx-perm-auditor", "AUDITOR");
		String body = json(Map.of("expectedVersion", 0, "enabled", true, "defaultAuthor", "编辑部",
				"commentEnabled", false, "onlyFansCanComment", false));
		String settingsPath = "/api/admin/sites/" + site + "/wechat/account/settings";

		login("wx-perm-editor");
		assertThat(putJson(settingsPath, body).statusCode()).isEqualTo(403);
		login("wx-perm-auditor");
		assertThat(putJson(settingsPath, body).statusCode()).isEqualTo(403);
		assertThat(get("/api/admin/sites/" + site + "/wechat/remote-articles?source=DRAFT").statusCode())
				.isEqualTo(403);
	}

	private void insertPublishing(Long siteId, long articleId, String publishId) {
		jdbc.update("""
				insert into wechat_article_link (
					site_id, article_id, synced_version, remote_media_id, publish_status, publish_id,
					created_at, updated_at
				) values (?, ?, 1, ?, 'PUBLISHING', ?, now(), now())
				""", siteId, articleId, "MEDIA-" + articleId, publishId);
	}

	@AfterAll
	static void stopServer() {
		SERVER.stop(0);
	}

	private static String baseUrl() {
		return "http://127.0.0.1:" + SERVER.getAddress().getPort();
	}

	private static void respondJson(HttpExchange exchange, String body) throws IOException {
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
		exchange.sendResponseHeaders(200, bytes.length);
		exchange.getResponseBody().write(bytes);
		exchange.close();
	}

	// ---- helpers ----

	private void createSite(String code) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + code + "\",\"name\":\"WeChat Site\"}").statusCode()).isEqualTo(201);
	}

	private void addMember(String siteCode, String username, String role) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now())", username, passwordHasher.hash(MEMBER_PASSWORD));
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, created_at)"
				+ " values (?, ?, now())", siteId, accountId);
		seedMembershipRole(siteId, accountId, role);
	}

	private void login(String username) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(username, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private String json(Map<String, Object> values) {
		try {
			return json.writeValueAsString(values);
		} catch (tools.jackson.core.JacksonException failure) {
			throw new IllegalStateException(failure);
		}
	}
}
