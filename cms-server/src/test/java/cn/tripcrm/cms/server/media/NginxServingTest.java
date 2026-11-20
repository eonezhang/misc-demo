package cn.tripcrm.cms.server.media;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.utility.DockerImageName;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 14 的 nginx 直出验收：用本仓库的开发用 nginx 配置真正起一个 nginx 容器，
 * 对外只断言 HTTP 行为——目录路径不返回文件清单、对视频的 Range 请求回 206 且内容范围正确。
 * 挂载的上传目录与 docker-compose.dev.yml 里的共享卷是同一个形状（{@code root /uploads}）。
 */
class NginxServingTest {

	/** Gradle 的 Test 任务工作目录是项目根目录；配置本身由 compose 与这里共用同一份。 */
	private static final Path NGINX_CONF = Path.of("docker/nginx.conf");
	private static final String FILE_PATH = "/news/202611/clip.mp4";

	@Test
	void nginxDisablesDirectoryListingAndServesByteRanges() throws Exception {
		assertThat(Files.isRegularFile(NGINX_CONF))
				.as("开发用 nginx 配置必须存在，compose 与本测试共用同一份").isTrue();
		byte[] config = Files.readAllBytes(NGINX_CONF);
		byte[] video = new byte[2048];
		for (int index = 0; index < video.length; index++) {
			video[index] = (byte) (index % 251);
		}

		GenericContainer<?> nginx = new GenericContainer<>(DockerImageName.parse("nginx:1.27-alpine"))
				.withExposedPorts(80)
				.withCopyToContainer(Transferable.of(config), "/etc/nginx/conf.d/default.conf")
				.withCopyToContainer(Transferable.of(video), "/uploads" + FILE_PATH);
		nginx.start();
		try {
			HttpClient http = HttpClient.newHttpClient();
			String origin = "http://" + nginx.getHost() + ":" + nginx.getMappedPort(80);

			HttpResponse<byte[]> full = http.send(
					HttpRequest.newBuilder(URI.create(origin + FILE_PATH)).GET().build(),
					HttpResponse.BodyHandlers.ofByteArray());
			assertThat(full.statusCode()).as("静态文件可直出").isEqualTo(200);
			assertThat(full.body()).isEqualTo(video);
			assertThat(full.headers().firstValue("Accept-Ranges")).as("原生支持字节范围").contains("bytes");

			HttpResponse<byte[]> ranged = http.send(
					HttpRequest.newBuilder(URI.create(origin + FILE_PATH))
							.header("Range", "bytes=10-19").GET().build(),
					HttpResponse.BodyHandlers.ofByteArray());
			assertThat(ranged.statusCode()).as("视频拖动用 Range 返回 206").isEqualTo(206);
			assertThat(ranged.headers().firstValue("Content-Range"))
					.contains("bytes 10-19/" + video.length);
			assertThat(ranged.body()).isEqualTo(Arrays.copyOfRange(video, 10, 20));

			HttpResponse<String> directory = http.send(
					HttpRequest.newBuilder(URI.create(origin + "/news/202611/")).GET().build(),
					HttpResponse.BodyHandlers.ofString());
			assertThat(directory.statusCode()).as("目录路径不返回文件清单").isIn(403, 404);
			assertThat(directory.body()).doesNotContain("clip.mp4").doesNotContain("Index of");
		} finally {
			nginx.stop();
		}
	}
}
