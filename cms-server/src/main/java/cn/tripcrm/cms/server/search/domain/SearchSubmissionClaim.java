package cn.tripcrm.cms.server.search.domain;

import java.util.Objects;

public record SearchSubmissionClaim(long id, SearchSubmissionIntent intent, String engineCode, int attempt) {

	public SearchSubmissionClaim {
		Objects.requireNonNull(intent, "intent");
		if (id <= 0) {
			throw new IllegalArgumentException("id must be positive");
		}
		if (engineCode == null || engineCode.isBlank()) {
			throw new IllegalArgumentException("engineCode must not be blank");
		}
		if (attempt <= 0) {
			throw new IllegalArgumentException("attempt must be positive");
		}
	}
}
