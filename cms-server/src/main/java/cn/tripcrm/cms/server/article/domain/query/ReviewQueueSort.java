package cn.tripcrm.cms.server.article.domain.query;

import java.util.Optional;

/** 审核队列允许的排序字段（白名单）：请求里的字段名只能落在这四项上。 */
public enum ReviewQueueSort {

	SUBMITTED_AT("submittedAt"),
	UPDATED_AT("updatedAt"),
	CREATED_AT("createdAt"),
	TITLE("title");

	private final String field;

	ReviewQueueSort(String field) {
		this.field = field;
	}

	public String field() {
		return field;
	}

	public static Optional<ReviewQueueSort> byField(String field) {
		for (ReviewQueueSort candidate : values()) {
			if (candidate.field.equals(field)) {
				return Optional.of(candidate);
			}
		}
		return Optional.empty();
	}
}
