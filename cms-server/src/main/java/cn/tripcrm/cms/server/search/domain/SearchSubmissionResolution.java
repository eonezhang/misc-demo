package cn.tripcrm.cms.server.search.domain;

import java.time.Instant;
import java.util.Objects;

public record SearchSubmissionResolution(SearchSubmissionState state, Instant nextAttemptAt) {

	public SearchSubmissionResolution {
		Objects.requireNonNull(state, "state");
		if (state == SearchSubmissionState.RETRY && nextAttemptAt == null) {
			throw new IllegalArgumentException("retry resolution requires nextAttemptAt");
		}
		if (state != SearchSubmissionState.RETRY && nextAttemptAt != null) {
			throw new IllegalArgumentException("terminal resolution must not have nextAttemptAt");
		}
	}

	public static SearchSubmissionResolution accepted() {
		return new SearchSubmissionResolution(SearchSubmissionState.SUCCEEDED, null);
	}

	public static SearchSubmissionResolution retryAt(Instant nextAttemptAt) {
		return new SearchSubmissionResolution(SearchSubmissionState.RETRY, nextAttemptAt);
	}

	public static SearchSubmissionResolution failed() {
		return new SearchSubmissionResolution(SearchSubmissionState.FAILED, null);
	}
}
