package cn.tripcrm.cms.server.search.infrastructure.config;

import cn.tripcrm.cms.server.search.application.SearchSubmissionProperties;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionRetryPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SearchSubmissionConfig {

	@Bean
	SearchSubmissionRetryPolicy searchSubmissionRetryPolicy(SearchSubmissionProperties properties) {
		return new SearchSubmissionRetryPolicy(
				properties.maxAttempts(),
				properties.initialRetryDelay(),
				properties.maximumRetryDelay());
	}
}
