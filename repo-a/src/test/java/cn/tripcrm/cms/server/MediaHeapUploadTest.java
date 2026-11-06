package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.domain.staff.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 07 验收："上传不落内存全量缓冲"。本类由 mediaHeapUploadTest 任务在 320m 的小堆里单独运行，
 * 大文件由客户端流式生成（也不落测试堆）。一次 192MB 上传若被服务端全量读进内存就会 OOM，
 * 只有流式落盘才能完成——通过状态码 201 这一外部行为来判定。
 */
class MediaHeapUploadTest extends HttpApiSeamTest {

	private static final String NEWS = "news";
	private static final String EDITOR = "heap-media-editor";
	private static final String MEMBER_PASSWORD = "MemberPassword123";
	private static final long UNDER_LIMIT = 192L * 1024 * 1024;
	private static final long OVER_LIMIT = 201L * 1024 * 1024;

	@Autowired
	private PasswordHasher passwordHasher;

	@BeforeEach
	void clearStorageRoot() throws IOException {
		deleteStoredFiles();
	}

	@AfterEach
	void removeMediaMembersAndSites() throws IOException {
		deleteStoredFiles();
		jdbc.update("delete from media_asset");
		jdbc.update("delete from site_membership");
		jdbc.update("delete from site");
		jdbc.update("delete from staff_account where username like 'heap-media-%'");
	}

	@Test
	void aLargeUploadCompletesUnderAHeapTooSmallToBufferIt()
			throws IOException, InterruptedException {
		// mediaHeapUploadTest 任务用 320m 堆跑本用例；全量读进内存的实现会 OOM 而非回 201。
		createSiteAndLoginEditor();

		HttpResponse<String> response = postLargeWav(UNDER_LIMIT);
		assertThat(response.statusCode())
				.as("192MB 上传在 320m 堆下完成：服务端没有把整个文件读进内存")
				.isEqualTo(201);
		String relative = (String) jsonOf(response).get("relativeAddress");
		assertThat(Files.size(MEDIA_STORAGE_ROOT.resolve(relative))).isEqualTo(UNDER_LIMIT);
		assertThat(jsonOf(response).get("thumbnailRelativeAddress")).isNull();
	}

	@Test
	void anUploadOverTwoHundredMegabytesIsAbortedWithNoPartialFile()
			throws IOException, InterruptedException {
		createSiteAndLoginEditor();

		HttpResponse<String> response = postLargeWav(OVER_LIMIT);
		assertThat(response.statusCode()).isEqualTo(413);
		assertThat(jsonOf(response)).containsEntry("code", "MEDIA_TOO_LARGE");
		assertThat(storedFileCount()).as("超限中途中止，不留半成品文件")
				.isZero();
	}

	// ---------------------------------------------------------------- helpers

	private void createSiteAndLoginEditor() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + NEWS + "\",\"name\":\"News Site\"}").statusCode()).isEqualTo(201);
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now())", EDITOR, passwordHasher.hash(MEMBER_PASSWORD));
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, NEWS);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				EDITOR);
		jdbc.update("insert into site_membership (site_id, staff_account_id, role, created_at)"
				+ " values (?, ?, 'EDITOR', now())", siteId, accountId);
		assertThat(postJson("/api/admin/login", loginBody(EDITOR, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private HttpResponse<String> postLargeWav(long fileSize) throws IOException, InterruptedException {
		HttpRequest.BodyPublisher body = HttpRequest.BodyPublishers.ofInputStream(
				() -> multipartStream("large.wav", fileSize));
		return postMultipart(mediaPath(), body);
	}

	/** 边界 + 一个合法 WAV 头 + 其余全 0 + 收尾边界：全程流式生成，绝不物化大 byte[]。 */
	private InputStream multipartStream(String filename, long fileSize) {
		byte[] preamble = ascii("--" + MULTIPART_BOUNDARY + "\r\n"
				+ "Content-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n"
				+ "Content-Type: application/octet-stream\r\n\r\n");
		byte[] header = ascii("RIFF\0\0\0\0WAVEfmt ");
		byte[] footer = ascii("\r\n--" + MULTIPART_BOUNDARY + "--\r\n");
		InputStream body = new SequenceInputStream(
				new ByteArrayInputStream(header),
				new ZeroInputStream(fileSize - header.length));
		return new SequenceInputStream(
				new ByteArrayInputStream(preamble),
				new SequenceInputStream(body, new ByteArrayInputStream(footer)));
	}

	private static byte[] ascii(String value) {
		return value.getBytes(StandardCharsets.US_ASCII);
	}

	private long storedFileCount() throws IOException {
		if (!Files.exists(MEDIA_STORAGE_ROOT)) {
			return 0;
		}
		try (Stream<Path> walk = Files.walk(MEDIA_STORAGE_ROOT)) {
			return walk.filter(Files::isRegularFile).count();
		}
	}

	private void deleteStoredFiles() throws IOException {
		if (Files.exists(MEDIA_STORAGE_ROOT)) {
			try (Stream<Path> walk = Files.walk(MEDIA_STORAGE_ROOT)) {
				for (Path path : walk.filter(p -> !p.equals(MEDIA_STORAGE_ROOT))
						.sorted(Comparator.reverseOrder()).toList()) {
					Files.deleteIfExists(path);
				}
			}
		}
	}

	private String mediaPath() {
		return "/api/admin/sites/" + NEWS + "/media";
	}

	/** 产出指定数量的 0 字节，不持有大数组。 */
	private static final class ZeroInputStream extends InputStream {

		private long remaining;

		private ZeroInputStream(long size) {
			this.remaining = size;
		}

		@Override
		public int read() {
			if (remaining <= 0) {
				return -1;
			}
			remaining--;
			return 0;
		}

		@Override
		public int read(byte[] buffer, int offset, int length) {
			if (remaining <= 0) {
				return -1;
			}
			int count = (int) Math.min(length, remaining);
			Arrays.fill(buffer, offset, offset + count, (byte) 0);
			remaining -= count;
			return count;
		}
	}
}
