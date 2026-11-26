package cn.tripcrm.cms.server.search.domain;

import java.util.Objects;

public record SubmissionResult(SubmissionOutcome outcome, Integer httpStatus, String code, String message) {

	private static final int MAX_CODE_LENGTH = 64;
	private static final int MAX_MESSAGE_LENGTH = 500;

	public SubmissionResult {
		Objects.requireNonNull(outcome, "outcome");
		code = bounded(code, MAX_CODE_LENGTH);
		message = bounded(message, MAX_MESSAGE_LENGTH);
	}

	public static SubmissionResult accepted(Integer httpStatus, String code) {
		return new SubmissionResult(SubmissionOutcome.ACCEPTED, httpStatus, code, null);
	}

	public static SubmissionResult retryable(Integer httpStatus, String code, String message) {
		return new SubmissionResult(SubmissionOutcome.RETRYABLE, httpStatus, code, message);
	}

	public static SubmissionResult rejected(Integer httpStatus, String code, String message) {
		return new SubmissionResult(SubmissionOutcome.REJECTED, httpStatus, code, message);
	}

	private static String bounded(String value, int maximum) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String normalized = value.strip();
		return normalized.length() <= maximum ? normalized : normalized.substring(0, maximum);
	}
}
