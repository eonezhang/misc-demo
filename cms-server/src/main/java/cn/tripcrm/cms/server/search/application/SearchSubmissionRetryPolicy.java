package cn.tripcrm.cms.server.search.application;

import cn.tripcrm.cms.server.search.domain.SearchSubmissionClaim;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionResolution;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class SearchSubmissionRetryPolicy {

	private final SearchSubmissionProperties properties;

	public SearchSubmissionRetryPolicy(SearchSubmissionProperties properties) {
		this.properties = properties;
	}

	public SearchSubmissionResolution resolve(SearchSubmissionClaim claim, SubmissionResult result,
			Instant completedAt) {
		return switch (result.outcome()) {
			case ACCEPTED -> SearchSubmissionResolution.accepted();
			case REJECTED -> SearchSubmissionResolution.failed();
			case RETRYABLE -> claim.attempt() >= properties.maxAttempts()
					? SearchSubmissionResolution.failed()
					: SearchSubmissionResolution.retryAt(completedAt.plus(delayFor(claim.attempt())));
		};
	}

	Duration delayFor(int attempt) {
		Duration delay = properties.initialRetryDelay();
		for (int multiplier = 1; multiplier < attempt; multiplier++) {
			delay = doubleCapped(delay);
		}
		return delay;
	}

	private Duration doubleCapped(Duration delay) {
		try {
			Duration doubled = delay.multipliedBy(2);
			return doubled.compareTo(properties.maximumRetryDelay()) > 0
					? properties.maximumRetryDelay()
					: doubled;
		} catch (ArithmeticException overflow) {
			return properties.maximumRetryDelay();
		}
	}
}
