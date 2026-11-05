package cn.tripcrm.cms.server.infrastructure.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ApplicationClockConfig {

	/** 接缝二："现在几点"的唯一来源。生产为 UTC 系统时钟，测试注入可向前拨动的实现。 */
	@Bean
	Clock appClock() {
		return Clock.systemUTC();
	}
}
