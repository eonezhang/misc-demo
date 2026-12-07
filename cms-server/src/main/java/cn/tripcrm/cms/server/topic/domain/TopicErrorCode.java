package cn.tripcrm.cms.server.topic.domain;

import cn.tripcrm.cms.server.common.error.ErrorCode;
import java.util.List;

public enum TopicErrorCode implements ErrorCode {
	TOPIC_NOT_FOUND(404), TOPIC_VERSION_CONFLICT(409, "topicId", "currentVersion", "lastModifiedBy"),
	TOPIC_SLUG_CONFLICT(409, "slug"), TOPIC_SLUG_IMMUTABLE(409), TOPIC_NOT_EDITABLE(409, "reviewState"),
	TOPIC_INVALID_DOCUMENT(400, "reason"), TOPIC_INVALID_BLOCK(400, "reason"), TOPIC_INVALID_LINK(400, "target"),
	TOPIC_MEDIA_NOT_FOUND(400, "mediaId"), TOPIC_ARTICLE_NOT_FOUND(400, "articleId"),
	TOPIC_REVIEW_STATE_CONFLICT(409, "action", "reviewState"),
	TOPIC_PUBLICATION_STATE_CONFLICT(409, "action", "publicationState"),
	TOPIC_SELF_REVIEW_FORBIDDEN(403), TOPIC_DELETE_REQUIRES_WITHDRAWAL(409),
	TOPIC_SCHEDULE_CONFLICT(409), TOPIC_SCHEDULED_PUBLICATION_OUT_OF_WINDOW(400, "earliest", "latest");
	private final int status;
	private final List<String> args;
	TopicErrorCode(int status, String... args) { this.status = status; this.args = List.of(args); }
	public String code() { return name(); }
	public int httpStatus() { return status; }
	public List<String> messageArgNames() { return args; }
}
