package cn.tripcrm.cms.server.common;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 14 的开发基础设施验收：compose 自主提供 postgres/redis/nginx、宿主机端口不与相邻项目
 * 占用者冲突、上传目录与应用共享且不进版本库。这些是声明式配置，没有 HTTP 接缝可观察，
 * 因此断言落在"compose 声明了什么"与"git 是否真的忽略"上；nginx 的实际行为
 * （autoindex off、Range 206）另由 NginxServingTest 真起容器验证。
 */
class DevComposeConfigTest {

	private static final Path COMPOSE = Path.of("docker-compose.dev.yml");

	@Test
	void devComposeProvidesAllThreeServicesOnNonConflictingPortsSharingTheUploadDir() throws Exception {
		assertThat(Files.isRegularFile(COMPOSE)).isTrue();
		String compose = Files.readString(COMPOSE);

		assertThat(compose).contains("postgres:17", "redis:7-alpine", "nginx:1.27-alpine");

		// 宿主机 5432/6379 已被相邻项目容器占用：只断言映射的宿主机端口不含这两个值。
		Matcher ports = Pattern.compile("\"(\\d+):(\\d+)\"").matcher(compose);
		List<String> hostPorts = new ArrayList<>();
		while (ports.find()) {
			hostPorts.add(ports.group(1));
		}
		assertThat(hostPorts).as("三服务各自有端口映射").contains("5433", "6380", "8081")
				.doesNotContain("5432", "6379");

		assertThat(compose).as("nginx 与应用共享同一上传目录")
				.contains("./var/uploads:/uploads:ro");
	}

	@Test
	void theSharedUploadDirectoryIsNotTrackedByVersionControl() throws Exception {
		// 真实行为：让 git 裁定而非比对 .gitignore 文本。
		Process process = new ProcessBuilder("git", "check-ignore", "-q", "var/uploads/news/probe.png")
				.start();
		assertThat(process.waitFor()).as("git 忽略 var/uploads 下的文件").isZero();
	}
}
