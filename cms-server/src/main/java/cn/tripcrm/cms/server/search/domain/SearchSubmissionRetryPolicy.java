package cn.tripcrm.cms.server.search.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * 搜索引擎提交失败时的有界指数退避与终止裁定策略（纯领域策略，无框架依赖）。
 */
public final class SearchSubmissionRetryPolicy {

	private final int maxAttempts;
	private final Duration initialRetryDelay;
	private final Duration maximumRetryDelay;

	public SearchSubmissionRetryPolicy(int maxAttempts, Duration initialRetryDelay, Duration maximumRetryDelay) {
		if (maxAttempts <= 0) {
			throw new IllegalArgumentException("maxAttempts must be positive");
		}
		this.maxAttempts = maxAttempts;
		this.initialRetryDelay = Objects.requireNonNull(initialRetryDelay, "initialRetryDelay");
		this.maximumRetryDelay = Objects.requireNonNull(maximumRetryDelay, "maximumRetryDelay");
	}

	public SearchSubmissionResolution resolve(SearchSubmissionClaim claim, SubmissionResult result,
			Instant completedAt) {
		return switch (result.outcome()) {
			case ACCEPTED -> SearchSubmissionResolution.accepted();
			case REJECTED -> SearchSubmissionResolution.failed();
			case RETRYABLE -> claim.attempt() >= maxAttempts
					? SearchSubmissionResolution.failed()
					: SearchSubmissionResolution.retryAt(completedAt.plus(delayFor(claim.attempt())));
		};
	}

	public Duration delayFor(int attempt) {
		Duration delay = initialRetryDelay;
		for (int multiplier = 1; multiplier < attempt; multiplier++) {
			delay = doubleCapped(delay);
		}
		return delay;
	}

	private Duration doubleCapped(Duration delay) {
		try {
			Duration doubled = delay.multipliedBy(2);
			return doubled.compareTo(maximumRetryDelay) > 0 ? maximumRetryDelay : doubled;
		} catch (ArithmeticException overflow) {
			return maximumRetryDelay;
		}
	}
}
