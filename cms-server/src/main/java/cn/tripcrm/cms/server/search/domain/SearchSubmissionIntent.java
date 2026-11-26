package cn.tripcrm.cms.server.search.domain;

import java.net.URI;
import java.time.Instant;
import java.util.Objects;

public record SearchSubmissionIntent(Long siteId, String siteCode, String sourceType, long sourceId,
		SearchChangeType changeType, String publicUrl, long sourceVersion, Instant occurredAt) {

	public SearchSubmissionIntent {
		Objects.requireNonNull(siteId, "siteId");
		siteCode = requiredText(siteCode, "siteCode");
		sourceType = requiredText(sourceType, "sourceType");
		if (sourceId <= 0) {
			throw new IllegalArgumentException("sourceId must be positive");
		}
		Objects.requireNonNull(changeType, "changeType");
		publicUrl = requiredPublicUrl(publicUrl);
		if (sourceVersion <= 0) {
			throw new IllegalArgumentException("sourceVersion must be positive");
		}
		Objects.requireNonNull(occurredAt, "occurredAt");
	}

	private static String requiredText(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(field + " must not be blank");
		}
		return value;
	}

	private static String requiredPublicUrl(String value) {
		URI uri = URI.create(requiredText(value, "publicUrl"));
		if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
			throw new IllegalArgumentException("publicUrl must be an absolute HTTPS URL");
		}
		return uri.toString();
	}
}
