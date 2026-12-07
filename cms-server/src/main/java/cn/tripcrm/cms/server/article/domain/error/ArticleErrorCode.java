package cn.tripcrm.cms.server.article.domain.error;

import cn.tripcrm.cms.server.common.error.ErrorCode;

import java.util.List;

/** 文章、审核、发布与前台查询模块错误码。 */
public enum ArticleErrorCode implements ErrorCode {

	INVALID_ARTICLE_REQUEST(400),
	ARTICLE_NOT_FOUND(404),
	ARTICLE_SLUG_CONFLICT(409, "slug"),
	PUBLISHED_ARTICLE_SLUG_IMMUTABLE(409),
	ARTICLE_VERSION_CONFLICT(409, "articleId", "currentVersion", "lastModifiedBy"),
	ARTICLE_NOT_EDITABLE(409, "reviewState"),
	INVALID_ARTICLE_REVIEW_REQUEST(400),
	SELF_REVIEW_FORBIDDEN(403),
	INVALID_REVIEW_QUEUE_QUERY(400),
	ARTICLE_SUBMISSION_REJECTED(400),
	ARTICLE_REVIEW_STATE_CONFLICT(409, "action", "reviewState"),
	ARTICLE_TAG_LIMIT_EXCEEDED(400, "limit", "actual"),
	SCHEDULED_PUBLICATION_OUT_OF_WINDOW(400, "earliest", "latest"),
	ARTICLE_SCHEDULE_CONFLICT(409, "reviewState", "scheduled"),
	ARTICLE_PUBLICATION_STATE_CONFLICT(409, "action", "publicationState"),
	ARTICLE_DIFF_NOT_AVAILABLE(409),
	ARTICLE_DELETE_REQUIRES_WITHDRAWAL(409, "articleId", "publicationState", "reviewState"),
	INVALID_PUBLIC_QUERY(400);

	private final int httpStatus;
	private final List<String> messageArgNames;

	ArticleErrorCode(int httpStatus, String... messageArgNames) {
		this.httpStatus = httpStatus;
		this.messageArgNames = List.of(messageArgNames);
	}

	@Override
	public String code() {
		return name();
	}

	@Override
	public int httpStatus() {
		return httpStatus;
	}

	@Override
	public List<String> messageArgNames() {
		return messageArgNames;
	}
}
