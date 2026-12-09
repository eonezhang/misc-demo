package cn.tripcrm.cms.server.media;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;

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
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 07 验收（HTTP 主接缝）：上传返回媒体标识/类型/相对地址/原始文件名/缩略图相对地址、
 * 按站点分目录且文件名不可猜、图片解码判定与缩略图必成、webp 解码与缩略图、音视频手写签名核验、
 * 大小上限中途中止无残留、重复上传独立资产、列表筛选与全站共享、他站成员 404。
 *
 * <p>落盘副作用通过返回的相对地址 + 临时存储根直接断言（spec §接缝）。
 */
class MediaApiTest extends HttpApiSeamTest {

	/** 站点编码按测试方法唯一：临时存储根进程内共享，媒体按站点分目录，各测试互不占用对方的文件。 */
	private final String NEWS = uniqueSiteCode("news");
	private final String TRAVEL = uniqueSiteCode("travel");
	private static final String EDITOR = "media-editor";
	private static final String SECOND_EDITOR = "media-editor-two";
	private static final String ADMIN = "media-admin";
	private static final String AUDITOR = "media-auditor";
	private static final String OTHER_SITE_ADMIN = "media-travel-admin";
	private static final String MEMBER_PASSWORD = "MemberPassword123";
	private static final int IMAGE_WIDTH = 1000;
	private static final int IMAGE_HEIGHT = 800;

	@Autowired
	private PasswordHasher passwordHasher;

	@Test
	void uploadReturnsIdentityTypeRelativeAddressesOriginalFilenameAndThumbnail()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		byte[] png = imageBytes("png");

		HttpResponse<String> response = postFile(mediaPath(NEWS), "garden.png", png);
		assertThat(response.statusCode()).isEqualTo(201);
		Map<String, Object> body = jsonOf(response);
		assertThat(((Number) body.get("id")).longValue()).isPositive();
		assertThat(body).containsEntry("type", "png")
				.containsEntry("category", "IMAGE")
				.containsEntry("originalFilename", "garden.png")
				.containsEntry("uploaderUsername", EDITOR);
		assertThat(((Number) body.get("sizeBytes")).longValue()).isEqualTo(png.length);

		String relative = (String) body.get("relativeAddress");
		String thumbnail = (String) body.get("thumbnailRelativeAddress");
		assertThat(relative).matches(NEWS + "/\\d{6}/[0-9a-f-]{36}\\.png");
		assertThat(relative).as("原始文件名只入库，不进路径").doesNotContain("garden");
		assertThat(thumbnail).isNotNull().endsWith("-thumb.jpg");
		assertThat(Files.readAllBytes(MEDIA_STORAGE_ROOT.resolve(relative))).isEqualTo(png);
		assertJpegThumbnail(thumbnail, 480);
	}

	@Test
	void allImageFormatsProduceAReal480pxJpegThumbnail() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);

		for (String format : List.of("png", "jpg", "gif")) {
			HttpResponse<String> response = postFile(mediaPath(NEWS), "picture." + format,
					imageBytes(format));
			assertThat(response.statusCode()).as(format + " 上传成功").isEqualTo(201);
			assertJpegThumbnail((String) jsonOf(response).get("thumbnailRelativeAddress"), 480);
		}
	}

	@Test
	void audioAndVideoUploadsHaveNoThumbnail() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);

		for (String name : List.of("tone.wav", "song.mp3", "clip.mp4")) {
			HttpResponse<String> response = postFile(mediaPath(NEWS), name, signedBytes(extensionOf(name)));
			assertThat(response.statusCode()).as(name).isEqualTo(201);
			Map<String, Object> body = jsonOf(response);
			assertThat(body.get("thumbnailRelativeAddress")).isNull();
			String relative = (String) body.get("relativeAddress");
			assertThat(Files.exists(MEDIA_STORAGE_ROOT.resolve(relative))).isTrue();
			assertThat(storedFileCount()).as("音视频不生成缩略图文件")
					.isEqualTo(numberOfUploadedOriginals());
		}
	}

	@Test
	void pathsAreScopedPerSiteAndNeverContainTheOriginalFilename() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		createSite(TRAVEL, "Travel Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(TRAVEL, SECOND_EDITOR, "EDITOR");
		byte[] png = imageBytes("png");

		login(EDITOR);
		String newsRelative = (String) jsonOf(postFile(mediaPath(NEWS), "shared-name.png", png))
				.get("relativeAddress");
		login(SECOND_EDITOR);
		String travelRelative = (String) jsonOf(postFile(mediaPath(TRAVEL), "shared-name.png", png))
				.get("relativeAddress");

		assertThat(newsRelative).startsWith(NEWS + "/");
		assertThat(travelRelative).startsWith(TRAVEL + "/");
		assertThat(newsRelative).isNotEqualTo(travelRelative);
		assertThat(newsRelative).doesNotContain("shared-name");
		assertThat(travelRelative).doesNotContain("shared-name");
	}

	@Test
	void anUndecodableImageIsRejectedAndNoFileSurvives() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		byte[] notAnImage = "this is definitely not a png".getBytes(StandardCharsets.UTF_8);

		HttpResponse<String> response = postFile(mediaPath(NEWS), "broken.png", notAnImage);
		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(jsonOf(response)).containsEntry("code", "MEDIA_DECODE_FAILED");
		assertThat(storedFileCount()).as("解码失败即拒绝，已写入的原文件被回滚")
				.isZero();
	}

	@Test
	void anImageOverThePixelLimitIsRejectedBeforeFullDecodeAndNoFileSurvives() throws Exception {
		try (ConfigurableApplicationContext strict = startAnotherApplication(
				"cms.media.storage-root=" + MEDIA_STORAGE_ROOT,
				"cms.media.max-image-pixels=100000")) {
			String base = originOf(strict);
			assertThat(postJsonAt(base, "/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
					.statusCode()).isEqualTo(200);
			assertThat(postJsonAt(base, "/api/admin/sites",
					"{\"siteCode\":\"" + NEWS + "\",\"name\":\"News Site\"}").statusCode()).isEqualTo(201);
			addMember(NEWS, EDITOR, "EDITOR");
			assertThat(postJsonAt(base, "/api/admin/login", loginBody(EDITOR, MEMBER_PASSWORD))
					.statusCode()).isEqualTo(200);

			// 1000×800 = 800k 像素，远超该部署的 10 万上限；字节数却完全合法。
			HttpResponse<String> response = postMultipartAt(base, mediaPath(NEWS),
					HttpRequest.BodyPublishers.ofByteArray(multipartBody("huge.png", imageBytes("png"))));
			assertThat(response.statusCode()).isEqualTo(400);
			assertThat(jsonOf(response)).containsEntry("code", "MEDIA_DECODE_FAILED");
			assertThat(storedFileCount()).as("像素超限即拒绝，已写入的原文件被回滚").isZero();
		}
	}

	@Test
	void anMp4WithAFreeBoxBeforeFtypIsAccepted() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		byte[] clip = new byte[4096];
		byte[] header = ascii("\0\0\0\u0008free\0\0\0\u0018ftypisom");
		System.arraycopy(header, 0, clip, 0, header.length);

		HttpResponse<String> response = postFile(mediaPath(NEWS), "padded.mp4", clip);
		assertThat(response.statusCode()).as("ftyp 前有 free 填充 box 仍是合法 MP4").isEqualTo(201);
	}

	@Test
	void aFailedSignatureCheckRollsBackTheWrittenFile() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		byte[] html = "<!doctype html><html><body>pretend mp4</body></html>".getBytes(StandardCharsets.UTF_8);

		HttpResponse<String> response = postFile(mediaPath(NEWS), "fake.mp4", html);
		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(jsonOf(response)).containsEntry("code", "MEDIA_SIGNATURE_MISMATCH");
		assertThat(storedFileCount()).as("签名核验失败时已落盘的文件不留存")
				.isZero();
	}

	@Test
	void webpIsDecodedAndThumbnailed() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);

		HttpResponse<String> response = postFile(mediaPath(NEWS), "modern.webp", imageBytes("webp"));
		assertThat(response.statusCode()).isEqualTo(201);
		Map<String, Object> body = jsonOf(response);
		assertThat((String) body.get("relativeAddress")).matches(NEWS + "/\\d{6}/[0-9a-f-]{36}\\.webp");
		assertJpegThumbnail((String) body.get("thumbnailRelativeAddress"), 480);
	}

	@Test
	void undecodableWebpIsRejectedWithoutResidue() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		byte[] fakeWebp = "RIFF\0\0\0\0WEBPnot really a webp".getBytes(StandardCharsets.US_ASCII);

		HttpResponse<String> response = postFile(mediaPath(NEWS), "broken.webp", fakeWebp);
		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(jsonOf(response)).containsEntry("code", "MEDIA_DECODE_FAILED");
		assertThat(storedFileCount()).isZero();
	}

	@Test
	void extensionsOutsideTheWhitelistAreRejected() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);

		HttpResponse<String> response = postFile(mediaPath(NEWS), "virus.exe", new byte[]{1, 2, 3});
		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(jsonOf(response))
				.containsEntry("code", "MEDIA_TYPE_NOT_ALLOWED")
				.containsEntry("reason", "EXTENSION_NOT_ALLOWED");
		assertThat(storedFileCount()).isZero();
	}

	@Test
	void everyAudioVideoTypeRejectsATextOrHtmlFileWearingItsExtension()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		byte[] text = "hello, I am plain text, not a media file".getBytes(StandardCharsets.UTF_8);

		for (String name : List.of("a.wav", "a.mp3", "a.mp4")) {
			HttpResponse<String> response = postFile(mediaPath(NEWS), name, text);
			assertThat(response.statusCode()).as(name).isEqualTo(400);
			assertThat(jsonOf(response)).containsEntry("code", "MEDIA_SIGNATURE_MISMATCH");
		}
		assertThat(storedFileCount()).isZero();
	}

	@Test
	void anImageOverTenMegabytesIsAbortedMidStreamWithNoPartialFile()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		byte[] oversized = new byte[11 * 1024 * 1024];

		HttpResponse<String> response = postFile(mediaPath(NEWS), "huge.png", oversized);
		assertThat(response.statusCode()).isEqualTo(413);
		assertThat(jsonOf(response)).containsEntry("code", "MEDIA_TOO_LARGE");
		assertThat(storedFileCount()).as("超限在传输途中中止，不留半成品")
				.isZero();
	}

	@Test
	void aLargeAudioFileUnderTheLimitIsAcceptedAndFullyWritten()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		byte[] wav = signedBytesOfSize("wav", 16 * 1024 * 1024);

		HttpResponse<String> response = postFile(mediaPath(NEWS), "long.wav", wav);
		assertThat(response.statusCode()).isEqualTo(201);
		String relative = (String) jsonOf(response).get("relativeAddress");
		assertThat(Files.size(MEDIA_STORAGE_ROOT.resolve(relative))).isEqualTo(wav.length);
	}

	@Test
	void uploadingTheSameFileTwiceCreatesTwoIndependentAssets()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		byte[] png = imageBytes("png");

		Map<String, Object> first = jsonOf(postFile(mediaPath(NEWS), "same.png", png));
		Map<String, Object> second = jsonOf(postFile(mediaPath(NEWS), "same.png", png));

		assertThat(((Number) first.get("id")).longValue())
				.isNotEqualTo(((Number) second.get("id")).longValue());
		assertThat(first.get("relativeAddress")).isNotEqualTo(second.get("relativeAddress"));
		assertThat(Files.exists(MEDIA_STORAGE_ROOT.resolve((String) first.get("relativeAddress")))).isTrue();
		assertThat(Files.exists(MEDIA_STORAGE_ROOT.resolve((String) second.get("relativeAddress")))).isTrue();
	}

	@Test
	void everySiteAccountSeesTheWholeSharedLibrary() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, AUDITOR, "AUDITOR");

		login(EDITOR);
		postFile(mediaPath(NEWS), "by-editor.png", imageBytes("png"));
		login(ADMIN);
		postFile(mediaPath(NEWS), "by-admin.wav", signedBytes("wav"));

		// AUDITOR 不持 media:upload，但只要是本站成员就能看到全部媒体。
		login(AUDITOR);
		assertThat(itemsOf(get(mediaPath(NEWS)))).as("审核者可见两人上传的全部媒体")
				.hasSize(2);
		assertThat(postFile(mediaPath(NEWS), "nope.png", imageBytes("png")).statusCode())
				.as("审核者无 media:upload").isEqualTo(403);

		login(EDITOR);
		assertThat(itemsOf(get(mediaPath(NEWS)))).as("编辑者同样可见他人上传的媒体")
				.hasSize(2);
	}

	@Test
	void theListSupportsTypeFilenameUploaderAndTimeFilters() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		login(EDITOR);
		postFile(mediaPath(NEWS), "garden.png", imageBytes("png"));
		postFile(mediaPath(NEWS), "portrait.jpg", imageBytes("jpg"));
		postFile(mediaPath(NEWS), "ambience.wav", signedBytes("wav"));
		long editorId = accountId(EDITOR);
		login(ADMIN);
		postFile(mediaPath(NEWS), "clip.mp4", signedBytes("mp4"));

		assertThat(itemsOf(get(mediaPath(NEWS) + "?type=png"))).hasSize(1);
		assertThat(itemsOf(get(mediaPath(NEWS) + "?type=IMAGE")))
				.as("按类别筛出 png 与 jpg").hasSize(2);
		assertThat(itemsOf(get(mediaPath(NEWS) + "?q=garden"))).hasSize(1);
		assertThat(itemsOf(get(mediaPath(NEWS) + "?q=PORTRAIT")))
				.as("原始文件名模糊不区分大小写").hasSize(1);
		assertThat(itemsOf(get(mediaPath(NEWS) + "?uploaderId=" + editorId))).hasSize(3);

		String past = Instant.now().minus(Duration.ofDays(1)).toString();
		String future = Instant.now().plus(Duration.ofDays(1)).toString();
		assertThat(itemsOf(get(mediaPath(NEWS) + "?createdTo=" + past)))
				.as("结束时间早于全部上传").isEmpty();
		assertThat(itemsOf(get(mediaPath(NEWS) + "?createdFrom=" + future)))
				.as("开始时间晚于全部上传").isEmpty();
		assertThat(itemsOf(get(mediaPath(NEWS) + "?createdFrom=" + past))).hasSize(4);
	}

	@Test
	void theListIsPaginatedAndRejectsInvalidQueryParameters() throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);

		Map<String, Object> empty = jsonOf(get(mediaPath(NEWS)));
		assertThat(empty).containsEntry("total", 0).containsEntry("page", 0)
				.containsEntry("size", 20).containsEntry("totalPages", 0);

		HttpResponse<String> badPage = get(mediaPath(NEWS) + "?page=-1");
		assertThat(badPage.statusCode()).isEqualTo(400);
		assertThat(jsonOf(badPage)).containsEntry("code", "INVALID_MEDIA_REQUEST");
		assertThat(jsonOf(badPage).get("errors")).isEqualTo(Map.of("page", "PAGE_OUT_OF_RANGE"));

		HttpResponse<String> badSize = get(mediaPath(NEWS) + "?size=0");
		assertThat(jsonOf(badSize)).containsEntry("code", "INVALID_MEDIA_REQUEST");
		assertThat(jsonOf(badSize).get("errors")).isEqualTo(Map.of("size", "SIZE_OUT_OF_RANGE"));

		HttpResponse<String> badType = get(mediaPath(NEWS) + "?type=bogus");
		assertThat(jsonOf(badType)).containsEntry("code", "INVALID_MEDIA_REQUEST");
		assertThat(jsonOf(badType).get("errors")).isEqualTo(Map.of("type", "UNKNOWN_TYPE"));

		HttpResponse<String> badCreatedFrom = get(mediaPath(NEWS) + "?createdFrom=not-a-time");
		assertThat(jsonOf(badCreatedFrom)).containsEntry("code", "INVALID_MEDIA_REQUEST");
		assertThat(jsonOf(badCreatedFrom).get("errors")).isEqualTo(Map.of("createdFrom", "INVALID_TIMESTAMP"));
	}

	@Test
	void uploadRequiresLoginAndMediaUploadPermission() throws IOException, InterruptedException {
		// 直接插库建站，不借 createSite 建立超管会话；先取一次后台 GET 拿到 CSRF cookie（浏览器方式）。
		jdbc.update("insert into site (site_code, name, enabled, created_at) values (?, ?, true, now())",
				NEWS, "News Site");
		addMember(NEWS, AUDITOR, "AUDITOR");

		assertThat(get(mediaPath(NEWS)).statusCode()).as("未登录读取").isEqualTo(401);
		assertThat(postFile(mediaPath(NEWS), "x.png", imageBytes("png")).statusCode())
				.as("未登录上传").isEqualTo(401);

		login(AUDITOR);
		HttpResponse<String> forbidden = postFile(mediaPath(NEWS), "x.png", imageBytes("png"));
		assertThat(forbidden.statusCode()).as("审核者无 media:upload").isEqualTo(403);
		assertThat(jsonOf(forbidden)).containsEntry("code", "FORBIDDEN");
	}

	@Test
	void membersOfAnotherSiteGetNotFoundOnBothMediaEndpoints()
			throws IOException, InterruptedException {
		createSite(NEWS, "News Site");
		createSite(TRAVEL, "Travel Site");
		addMember(TRAVEL, OTHER_SITE_ADMIN, "ADMIN");
		login(OTHER_SITE_ADMIN);

		assertThat(get(mediaPath(NEWS)).statusCode()).isEqualTo(404);
		assertThat(jsonOf(get(mediaPath(NEWS)))).containsEntry("code", "SITE_NOT_FOUND");
		assertThat(postFile(mediaPath(NEWS), "x.png", imageBytes("png")).statusCode())
				.isEqualTo(404);
	}

	// ---------------------------------------------------------------- helpers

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

	private byte[] imageBytes(String format) throws IOException {
		BufferedImage image = new BufferedImage(IMAGE_WIDTH, IMAGE_HEIGHT, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = image.createGraphics();
		graphics.setColor(new Color(40, 90, 140));
		graphics.fillRect(0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
		graphics.setColor(Color.WHITE);
		graphics.fillOval(100, 100, 600, 500);
		graphics.dispose();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		assertThat(ImageIO.write(image, format, out)).as("生成 " + format + " fixture").isTrue();
		return out.toByteArray();
	}

	/** 带合法文件头的最小音视频内容；其余字节任意（签名核验只看头部）。 */
	private byte[] signedBytes(String extension) {
		return signedBytesOfSize(extension, 4096);
	}

	private byte[] signedBytesOfSize(String extension, int size) {
		byte[] bytes = new byte[Math.max(size, 16)];
		byte[] header = switch (extension) {
			case "wav" -> ascii("RIFF\0\0\0\0WAVEfmt ");
			case "mp3" -> ascii("ID3\u0004\0\0\0\0\0\0");
			case "mp4" -> ascii("\0\0\0\u0018ftypisom\0\0\0\0");
			default -> throw new IllegalArgumentException(extension);
		};
		System.arraycopy(header, 0, bytes, 0, Math.min(header.length, bytes.length));
		return bytes;
	}

	private static String extensionOf(String filename) {
		return filename.substring(filename.lastIndexOf('.') + 1);
	}

	private void assertJpegThumbnail(String relativeAddress, int expectedLongEdge) throws IOException {
		Path path = MEDIA_STORAGE_ROOT.resolve(relativeAddress);
		assertThat(Files.exists(path)).isTrue();
		byte[] bytes = Files.readAllBytes(path);
		assertThat(bytes.length).isGreaterThan(2);
		assertThat(bytes[0] & 0xFF).as("JPEG SOI").isEqualTo(0xFF);
		assertThat(bytes[1] & 0xFF).isEqualTo(0xD8);
		BufferedImage image = ImageIO.read(path.toFile());
		assertThat(image).isNotNull();
		assertThat(Math.max(image.getWidth(), image.getHeight())).isEqualTo(expectedLongEdge);
	}

	/** 本测试站点目录下的文件数（原图与缩略图都计入）；站点目录尚未创建时为 0。 */
	private long storedFileCount() throws IOException {
		Path siteDirectory = MEDIA_STORAGE_ROOT.resolve(NEWS);
		if (!Files.exists(siteDirectory)) {
			return 0;
		}
		try (Stream<Path> walk = Files.walk(siteDirectory)) {
			return walk.filter(Files::isRegularFile).count();
		}
	}

	private int numberOfUploadedOriginals() {
		return jdbc.queryForObject("select count(*) from media_asset", Integer.class);
	}

	private long accountId(String username) {
		return jdbc.queryForObject("select id from staff_account where username = ?", Long.class, username);
	}

	private void createSite(String code, String name) throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + code + "\",\"name\":\"" + name + "\"}").statusCode()).isEqualTo(201);
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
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

	private String mediaPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/media";
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> itemsOf(HttpResponse<String> response) throws IOException {
		return (List<Map<String, Object>>) jsonOf(response).get("items");
	}
}
