package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.infrastructure.startup.DevDataSeedRunner;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 15 的暴露面与日志卫生：Actuator 只开健康检查、健康详情不出公网；
 * 生产档显式关闭 SQL 与参数绑定日志且不写日志文件。
 */
class OperationsHygieneApiTest extends HttpApiSeamTest {

	@Test
	void actuatorExposesOnlyHealthWithoutDetails() throws Exception {
		HttpResponse<String> health = get("/actuator/health");
		assertThat(health.statusCode()).isEqualTo(200);
		assertThat(health.body()).contains("\"status\":\"UP\"")
				.doesNotContain("components")
				.doesNotContain("details")
				.doesNotContain("db")
				.doesNotContain("redis");

		assertThat(get("/actuator/metrics").statusCode()).as("metrics 不可达").isEqualTo(404);
		assertThat(get("/actuator/env").statusCode()).as("env 不可达").isEqualTo(404);
		assertThat(get("/actuator/configprops").statusCode()).as("configprops 不可达").isEqualTo(404);
	}

	@Test
	void productionProfileDisablesSqlAndParameterBindingLogsAndWritesNoLogFile() {
		try (ConfigurableApplicationContext production = startAnotherApplication(
				"spring.profiles.active=prod")) {
			assertThat(production.getEnvironment().getProperty("logging.level.org.hibernate.SQL"))
					.isEqualToIgnoringCase("off");
			assertThat(production.getEnvironment()
					.getProperty("logging.level.org.hibernate.orm.jdbc.bind"))
					.isEqualToIgnoringCase("off");
			assertThat(production.getEnvironment().getProperty("logging.file.name"))
					.as("生产档不把日志写进文件").isNull();
			assertThat(production.getEnvironment()
					.getProperty("management.endpoints.web.exposure.include")).isEqualTo("health");
			assertThat(production.getEnvironment()
					.getProperty("management.endpoint.health.show-details")).isEqualTo("never");
			assertThat(production.getBeansOfType(DevDataSeedRunner.class))
					.as("生产档不加载 dev 种子 runner").isEmpty();
		}
	}
}
