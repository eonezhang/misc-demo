package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.domain.staff.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 14 验收（HTTP 主接缝）：引用即禁删（草稿正文、仅线上版本、封面/SEO 结构性引用）、
 * 无引用时 media:delete 持有者可删且原图与缩略图文件一并移除、文章软删后引用不再阻塞、
 * 撤回不解除引用、删除即停用（不再出现在媒体库、草稿里视为缺失）、无覆盖式更新接口、
 * 应用不提供媒体读取接口、权限与跨站矩阵。
 *
 * <p>落盘副作用通过返回的相对地址 + 临时存储根直接断言（spec §接缝）。
 */
class MediaDeletionApiTest extends HttpApiSeamTest {

	private static final String NEWS = "del-news";
	private static final String TRAVEL = "del-travel";
	private static final String EDITOR = "del-editor";
	private static final String AUDITOR = "del-auditor";
	private static final String ADMIN = "del-admin";
	private static final String OTHER_SITE_ADMIN = "del-travel-admin";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	@Autowired
	private PasswordHasher passwordHasher;

	@BeforeEach
	void clearStorageRoot() throws IOException {
		if (Files.exists(MEDIA_STORAGE_ROOT)) {
			try (Stream<Path> walk = Files.walk(MEDIA_STORAGE_ROOT)) {
				for (Path path : walk.filter(p -> !p.equals(MEDIA_STORAGE_ROOT))
						.sorted(Comparator.reverseOrder()).toList()) {
					Files.deleteIfExists(path);
				}
			}
		}
	}

	@AfterEach
	void removeFixtures() {
		jdbc.update("delete from published_version");
		jdbc.update("delete from review_record");
		jdbc.update("delete from article_tag");
		jdbc.update("delete from article_revision");
		jdbc.update("delete from article");
		jdbc.update("delete from site_tag");
		jdbc.update("delete from site_config_change");
		jdbc.update("delete from site_config_item");
		jdbc.update("delete from site_column");
		jdbc.update("delete from media_asset");
		jdbc.update("delete from site_membership");
		jdbc.update("delete from site");
		jdbc.update("delete from staff_account where username like 'del-%'");
	}

	@Test
	void anUnreferencedMediaCanBeDeletedAndBothFilesAreRemoved() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		Uploaded media = uploadPng(EDITOR);
		assertThat(Files.exists(fileOf(media.relativeAddress()))).isTrue();
		assertThat(Files.exists(fileOf(media.thumbnailRelativeAddress()))).isTrue();

		login(ADMIN);
		HttpResponse<String> deleted = deleteMedia(media.id());
		assertThat(deleted.statusCode()).isEqualTo(204);
		assertThat(Files.exists(fileOf(media.relativeAddress())))
				.as("删除时原文件经存储端口移除").isFalse();
		assertThat(Files.exists(fileOf(media.thumbnailRelativeAddress())))
				.as("删除时缩略图文件一并移除").isFalse();
		assertThat(itemsOf(get(mediaPath(NEWS)))).as("删除后媒体库不再列出")
				.isEmpty();
		assertThat(deleteMedia(media.id()).statusCode()).as("重复删除视为不存在")
				.isEqualTo(404);
	}

	@Test
	void mediaReferencedByDraftBodyCannotBeDeleted() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		Uploaded media = uploadPng(EDITOR);
		createDraft(EDITOR, draft("draft-one", "![Map](media://" + media.id() + ")"));

		login(ADMIN);
		HttpResponse<String> refused = deleteMedia(media.id());
		assertThat(refused.statusCode()).isEqualTo(409);
		assertThat(jsonOf(refused)).containsEntry("code", "MEDIA_HAS_REFERENCES");
		assertThat(Files.exists(fileOf(media.relativeAddress()))).as("被拒的删除不碰文件").isTrue();
	}

	@Test
	void aPlaceholderWithLeadingZerosStillBlocksDeletion() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		Uploaded media = uploadPng(EDITOR);
		// 写/读路径都用 Long.parseLong 解析 \d+，因此 media://0<id> 与 media://<id> 指向同一份媒体。
		createDraft(EDITOR, draft("leading-zero", "![Map](media://0" + media.id() + ")"));

		login(ADMIN);
		HttpResponse<String> refused = deleteMedia(media.id());
		assertThat(refused.statusCode()).as("前导零占位仍是引用，禁删").isEqualTo(409);
		assertThat(jsonOf(refused)).containsEntry("code", "MEDIA_HAS_REFERENCES");
	}

	@Test
	void mediaReferencedOnlyByThePublishedVersionCannotBeDeleted() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		long columnId = createColumn(NEWS, "news", "News");
		Uploaded media = uploadPng(EDITOR);
		long articleId = createDraft(EDITOR,
				draft("live-one", "![Map](media://" + media.id() + ")", columnId));
		submitAndApprove(articleId);

		// 再次编辑已上线文章：新的 Revision 不再引用该媒体，只有冻结的线上版本还引用它。
		login(EDITOR);
		HttpResponse<String> edited = putJson(articlePath(articleId),
				updateJson(3, "live-one", columnId, "Revised body without the image"));
		assertThat(edited.statusCode()).isEqualTo(200);

		login(ADMIN);
		HttpResponse<String> refused = deleteMedia(media.id());
		assertThat(refused.statusCode()).as("仅被线上版本引用同样禁删").isEqualTo(409);
		assertThat(jsonOf(refused)).containsEntry("code", "MEDIA_HAS_REFERENCES");
	}

	@Test
	void mediaUsedAsCoverImageCannotBeDeleted() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		Uploaded media = uploadPng(EDITOR);
		Map<String, Object> draft = draft("cover-one", "Plain body");
		draft.put("coverMediaId", media.id());
		createDraft(EDITOR, draft);

		login(ADMIN);
		HttpResponse<String> refused = deleteMedia(media.id());
		assertThat(refused.statusCode()).as("封面是结构性引用，禁删").isEqualTo(409);
		assertThat(jsonOf(refused)).containsEntry("code", "MEDIA_HAS_REFERENCES");
	}

	@Test
	void mediaUsedAsSeoShareImageCannotBeDeleted() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		Uploaded media = uploadPng(EDITOR);
		Map<String, Object> draft = draft("seo-one", "Plain body");
		draft.put("seo", Map.of("shareImageMediaId", media.id()));
		createDraft(EDITOR, draft);

		login(ADMIN);
		HttpResponse<String> refused = deleteMedia(media.id());
		assertThat(refused.statusCode()).as("SEO 分享图是结构性引用，禁删").isEqualTo(409);
		assertThat(jsonOf(refused)).containsEntry("code", "MEDIA_HAS_REFERENCES");
	}

	@Test
	void mediaUsedAsVideoPosterCannotBeDeleted() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		Uploaded video = upload(EDITOR, "clip.mp4", signedBytes("mp4"));
		Uploaded poster = uploadPng(EDITOR);
		createDraft(EDITOR, draft("poster-one",
				":::video{" + video.id() + " poster=" + poster.id() + "}:::"));

		login(ADMIN);
		HttpResponse<String> refused = deleteMedia(poster.id());
		assertThat(refused.statusCode()).as("视频封面（poster）占位也是引用").isEqualTo(409);
		assertThat(jsonOf(refused)).containsEntry("code", "MEDIA_HAS_REFERENCES");
	}

	@Test
	void mediaReferencedOnlyByThePublishedVersionPosterCannotBeDeleted() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		long columnId = createColumn(NEWS, "news", "News");
		Uploaded video = upload(EDITOR, "clip.mp4", signedBytes("mp4"));
		Uploaded poster = uploadPng(EDITOR);
		long articleId = createDraft(EDITOR, draft("poster-live",
				":::video{" + video.id() + " poster=" + poster.id() + "}:::", columnId));
		submitAndApprove(articleId);

		// 编辑后 Revision 不再引用封面图，只有冻结的线上版本仍带 poster 占位。
		login(EDITOR);
		assertThat(putJson(articlePath(articleId),
				updateJson(3, "poster-live", columnId, "Revised body without the video")).statusCode())
				.isEqualTo(200);

		login(ADMIN);
		HttpResponse<String> refused = deleteMedia(poster.id());
		assertThat(refused.statusCode()).as("仅线上版本的 poster 引用同样禁删").isEqualTo(409);
		assertThat(jsonOf(refused)).containsEntry("code", "MEDIA_HAS_REFERENCES");
	}

	@Test
	void structuralReferencesOnThePublishedVersionStillBlockDeletion() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		long columnId = createColumn(NEWS, "news", "News");
		Uploaded cover = uploadPng(EDITOR);
		Uploaded share = uploadPng(EDITOR);
		Map<String, Object> draft = draft("structured", "Plain body", columnId);
		draft.put("coverMediaId", cover.id());
		draft.put("seo", Map.of("shareImageMediaId", share.id()));
		long articleId = createDraft(EDITOR, draft);
		submitAndApprove(articleId);

		// 编辑后 Revision 去掉封面与分享图，只有冻结的线上版本仍持有它们。
		login(EDITOR);
		assertThat(putJson(articlePath(articleId),
				updateJson(3, "structured", columnId, "Plain body again")).statusCode()).isEqualTo(200);

		login(ADMIN);
		assertThat(deleteMedia(cover.id()).statusCode()).as("线上版本封面仍禁删").isEqualTo(409);
		assertThat(deleteMedia(share.id()).statusCode()).as("线上版本分享图仍禁删").isEqualTo(409);
	}

	@Test
	void softDeletingTheArticleReleasesItsMediaReferences() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		Uploaded media = uploadPng(EDITOR);
		long articleId = createDraft(EDITOR, draft("gone-one", "![Map](media://" + media.id() + ")"));

		login(ADMIN);
		assertThat(delete(articlePath(articleId)).statusCode()).as("普通草稿可软删").isEqualTo(204);

		HttpResponse<String> deleted = deleteMedia(media.id());
		assertThat(deleted.statusCode()).as("文章软删后其对媒体的引用不再阻塞").isEqualTo(204);
		assertThat(Files.exists(fileOf(media.relativeAddress()))).isFalse();
	}

	@Test
	void withdrawingAnArticleDoesNotReleaseItsMediaReferences() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		long columnId = createColumn(NEWS, "news", "News");
		Uploaded media = uploadPng(EDITOR);
		long articleId = createDraft(EDITOR,
				draft("withdrawn-one", "![Map](media://" + media.id() + ")", columnId));
		submitAndApprove(articleId);

		login(AUDITOR);
		assertThat(postJson(withdrawalPath(articleId),
				json(Map.of("expectedVersion", 3, "reason", "Retracting"))).statusCode()).isEqualTo(200);

		login(ADMIN);
		HttpResponse<String> refused = deleteMedia(media.id());
		assertThat(refused.statusCode()).as("撤回后内容仍在库里，引用不解除").isEqualTo(409);
		assertThat(jsonOf(refused)).containsEntry("code", "MEDIA_HAS_REFERENCES");
	}

	@Test
	void aDeletedMediaIsNoLongerListedAndIsTreatedAsMissingInNewDrafts() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		Uploaded media = uploadPng(EDITOR);

		login(ADMIN);
		assertThat(deleteMedia(media.id()).statusCode()).isEqualTo(204);

		assertThat(itemsOf(get(mediaPath(NEWS)))).isEmpty();
		login(EDITOR);
		HttpResponse<String> draft = postJson("/api/admin/sites/" + NEWS + "/articles",
				json(draft("after-delete", "![Map](media://" + media.id() + ")")));
		assertThat(draft.statusCode()).isEqualTo(201);
		assertThat(warningsOf(jsonOf(draft))).singleElement()
				.satisfies(warning -> {
					assertThat(warning).containsEntry("code", "MEDIA_NOT_FOUND");
					assertThat(((Number) warning.get("mediaId")).longValue()).isEqualTo(media.id());
				});
	}

	@Test
	void deleteRequiresMediaDeletePermissionAndMembership() throws Exception {
		createSite(NEWS, "News Site");
		createSite(TRAVEL, "Travel Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		addMember(TRAVEL, OTHER_SITE_ADMIN, "ADMIN");
		Uploaded media = uploadPng(EDITOR);

		login(AUDITOR);
		HttpResponse<String> forbidden = deleteMedia(media.id());
		assertThat(forbidden.statusCode()).as("审核者无 media:delete").isEqualTo(403);
		assertThat(jsonOf(forbidden)).containsEntry("code", "FORBIDDEN");

		login(OTHER_SITE_ADMIN);
		HttpResponse<String> notFound = delete(mediaPath(NEWS) + "/" + media.id());
		assertThat(notFound.statusCode()).as("他站成员统一 404").isEqualTo(404);
		assertThat(jsonOf(notFound)).containsEntry("code", "SITE_NOT_FOUND");
		assertThat(Files.exists(fileOf(media.relativeAddress()))).isTrue();
	}

	@Test
	void filesAreImmutableBecauseThereIsNoOverwriteUpdateEndpoint() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		Uploaded media = uploadPng(EDITOR);
		byte[] original = Files.readAllBytes(fileOf(media.relativeAddress()));

		login(EDITOR);
		assertThat(putJson(mediaPath(NEWS) + "/" + media.id(), "{\"anything\":\"ignored\"}")
				.statusCode()).as("不存在覆盖式更新接口").isGreaterThanOrEqualTo(400);
		assertThat(patchJson(mediaPath(NEWS) + "/" + media.id(), "{\"anything\":\"ignored\"}")
				.statusCode()).isGreaterThanOrEqualTo(400);
		assertThat(Files.readAllBytes(fileOf(media.relativeAddress())))
				.as("原文件一经写入不可就地替换").isEqualTo(original);
	}

	@Test
	void theApplicationExposesNoMediaReadEndpoint() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		Uploaded media = uploadPng(EDITOR);

		login(EDITOR);
		assertThat(get(mediaPath(NEWS) + "/" + media.id()).statusCode())
				.as("应用不提供任何媒体读取接口，文件由 nginx 直出").isGreaterThanOrEqualTo(400);
		assertThat(get("/api/public/sites/" + NEWS + "/media/" + media.relativeAddress()).statusCode())
				.isGreaterThanOrEqualTo(400);
	}

	@Test
	void softDeletingAWithdrawnArticleReleasesItsPublishedVersionReferences() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		long columnId = createColumn(NEWS, "news", "News");
		Uploaded media = uploadPng(EDITOR);
		long articleId = createDraft(EDITOR,
				draft("live-gone", "![Map](media://" + media.id() + ")", columnId));
		submitAndApprove(articleId);

		// 先撤回（冻结的线上版本仍留在库里），再软删整篇文章。
		login(AUDITOR);
		assertThat(postJson(withdrawalPath(articleId),
				json(Map.of("expectedVersion", 3, "reason", "Retiring"))).statusCode()).isEqualTo(200);
		login(ADMIN);
		assertThat(delete(articlePath(articleId)).statusCode()).as("撤回后可软删").isEqualTo(204);

		HttpResponse<String> deleted = deleteMedia(media.id());
		assertThat(deleted.statusCode()).as("文章软删后冻结线上版本的引用也不再阻塞").isEqualTo(204);
	}

	// ---------------------------------------------------------------- helpers

	private Uploaded uploadPng(String username) throws Exception {
		return upload(username, "garden.png", imageBytes());
	}

	private Uploaded upload(String username, String filename, byte[] content) throws Exception {
		login(username);
		HttpResponse<String> response = postFile(mediaPath(NEWS), filename, content);
		assertThat(response.statusCode()).isEqualTo(201);
		Map<String, Object> body = jsonOf(response);
		return new Uploaded(((Number) body.get("id")).longValue(),
				(String) body.get("relativeAddress"), (String) body.get("thumbnailRelativeAddress"));
	}

	/** 带合法 mp4 文件头的最小音视频内容（签名核验只看头部）。 */
	private byte[] signedBytes(String extension) {
		byte[] bytes = new byte[4096];
		byte[] header = switch (extension) {
			case "mp4" -> ascii("\0\0\0\u0018ftypisom\0\0\0\0");
			default -> throw new IllegalArgumentException(extension);
		};
		System.arraycopy(header, 0, bytes, 0, Math.min(header.length, bytes.length));
		return bytes;
	}

	private HttpResponse<String> deleteMedia(long mediaId) throws IOException, InterruptedException {
		return delete(mediaPath(NEWS) + "/" + mediaId);
	}

	private Path fileOf(String relativeAddress) {
		return MEDIA_STORAGE_ROOT.resolve(relativeAddress);
	}

	private Map<String, Object> draft(String slug, String body) {
		return draft(slug, body, null);
	}

	private Map<String, Object> draft(String slug, String body, Long columnId) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("title", "Title");
		payload.put("slug", slug);
		payload.put("summary", "Summary");
		if (columnId != null) {
			payload.put("columnId", columnId);
		}
		payload.put("bodyMarkdown", body);
		payload.put("accessPolicy", "FREE");
		return payload;
	}

	private long createDraft(String username, Map<String, Object> payload) throws Exception {
		login(username);
		HttpResponse<String> created = postJson("/api/admin/sites/" + NEWS + "/articles", json(payload));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private void submitAndApprove(long articleId) throws Exception {
		login(EDITOR);
		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", 1))).statusCode()).isEqualTo(200);
		login(AUDITOR);
		assertThat(postJson(articlePath(articleId) + "/reviews",
				json(Map.of("expectedVersion", 2, "decision", "APPROVE"))).statusCode()).isEqualTo(200);
	}

	private long createColumn(String siteCode, String code, String name) throws Exception {
		login(ADMIN);
		HttpResponse<String> created = postJson("/api/admin/sites/" + siteCode + "/columns",
				json(Map.of("code", code, "name", name, "sortOrder", 10)));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private String updateJson(long expectedVersion, String slug, long columnId, String body) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("expectedVersion", expectedVersion);
		payload.put("title", "Revised");
		payload.put("slug", slug);
		payload.put("columnId", columnId);
		payload.put("summary", "Summary");
		payload.put("bodyMarkdown", body);
		return json(payload);
	}

	private HttpResponse<String> postFile(String path, String filename, byte[] content)
			throws IOException, InterruptedException {
		return postMultipart(path, HttpRequest.BodyPublishers.ofByteArray(multipartBody(filename, content)));
	}

	private byte[] multipartBody(String filename, byte[] content) throws IOException {
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		body.write(ascii("--" + MULTIPART_BOUNDARY + "\r\n"));
		body.write(ascii("Content-Disposition: form-data; name=\"file\"; filename=\""
				+ filename + "\"\r\n"));
		body.write(ascii("Content-Type: application/octet-stream\r\n\r\n"));
		body.write(content);
		body.write(ascii("\r\n--" + MULTIPART_BOUNDARY + "--\r\n"));
		return body.toByteArray();
	}

	private static byte[] ascii(String value) {
		return value.getBytes(StandardCharsets.US_ASCII);
	}

	private byte[] imageBytes() throws IOException {
		BufferedImage image = new BufferedImage(1000, 800, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = image.createGraphics();
		graphics.setColor(new Color(40, 90, 140));
		graphics.fillRect(0, 0, 1000, 800);
		graphics.setColor(Color.WHITE);
		graphics.fillOval(100, 100, 600, 500);
		graphics.dispose();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		assertThat(ImageIO.write(image, "png", out)).isTrue();
		return out.toByteArray();
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> itemsOf(HttpResponse<String> response) throws IOException {
		return (List<Map<String, Object>>) jsonOf(response).get("items");
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> warningsOf(Map<String, Object> article) {
		return (List<Map<String, Object>>) article.get("warnings");
	}

	private void createSite(String code, String name) throws Exception {
		loginAsSuperAdmin();
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + code + "\",\"name\":\"" + name + "\"}").statusCode()).isEqualTo(201);
	}

	private void loginAsSuperAdmin() throws Exception {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
	}

	private void addMember(String siteCode, String username, String role) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now())", username, passwordHasher.hash(MEMBER_PASSWORD));
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, role, created_at)"
				+ " values (?, ?, ?, now())", siteId, accountId, role);
	}

	private void login(String username) throws Exception {
		assertThat(postJson("/api/admin/login", loginBody(username, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private String mediaPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/media";
	}

	private String articlePath(long articleId) {
		return "/api/admin/sites/" + NEWS + "/articles/" + articleId;
	}

	private String withdrawalPath(long articleId) {
		return articlePath(articleId) + "/withdrawal";
	}

	private String json(Map<String, Object> payload) {
		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		}
	}

	private record Uploaded(long id, String relativeAddress, String thumbnailRelativeAddress) {
	}
}
