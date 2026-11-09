package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.application.staff.SuperAdminBootstrap;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import cn.tripcrm.cms.server.support.MutableClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 接缝二：应用级 Clock 端口（工单 01 验收项 9）。本工单只交付端口本身，
 * 预约发布的轮询入口（工单 11）就在这条端口上被直接调用与向前拨动。
 */
class ApplicationClockPortTest extends HttpApiSeamTest {

	private static final Instant FROZEN_NOW = Instant.parse("2026-01-01T00:00:00Z");

	@TestConfiguration
	static class MutableClockConfiguration {

		@Bean
		@Primary
		Clock testClock() {
			return new MutableClock(FROZEN_NOW);
		}
	}

	@Autowired
	private SuperAdminBootstrap bootstrap;

	@Autowired
	private Clock clock;

	@Test
	void theApplicationAsksTheInjectedClockForNowAndFollowsItForward() {
		((MutableClock) clock).advance(Duration.ofHours(6));

		jdbc.update("delete from staff_account");
		bootstrap.provision();

		assertThat(createdAtOfTheBootstrappedAccount())
				.as("the account's instant comes from the injected clock, not from the system wall")
				.isEqualTo(FROZEN_NOW.plus(Duration.ofHours(6)));
	}

	private Instant createdAtOfTheBootstrappedAccount() {
		return jdbc.queryForObject("select created_at from staff_account", Timestamp.class).toInstant();
	}

	/** 这条用例为了重新观察出生过程清空了账号表，交还给别的用例前必须补回来。 */
	// @AfterEach
	void handTheBootstrapAccountBackToTheOtherTestClasses() {
		jdbc.update("delete from staff_account");
		bootstrap.provision();
	}
}
