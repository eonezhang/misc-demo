package cn.tripcrm.cms.server.wechat.domain.error;

import cn.tripcrm.cms.server.common.error.ErrorCode;

import java.util.List;

/** 公众号模块的业务错误码；所有失败都经 BusinessException + 本枚举表达。 */
public enum WechatErrorCode implements ErrorCode {

	INVALID_WECHAT_REQUEST(400),
	WECHAT_ACCOUNT_NOT_CONFIGURED(409),
	WECHAT_ACCOUNT_DISABLED(409),
	WECHAT_ACCOUNT_NOT_FOUND(404),
	WECHAT_ARTICLE_NOT_PUBLISHED(409),
	WECHAT_ARTICLE_SLUG_MISSING(400),
	WECHAT_ACCESS_POLICY_UNSUPPORTED(400),
	WECHAT_COVER_REQUIRED(400),
	WECHAT_COVER_INVALID(400),
	WECHAT_CONTENT_INVALID(400),
	WECHAT_DRAFT_NOT_FOUND(404),
	WECHAT_DRAFT_OUT_OF_DATE(409),
	WECHAT_REMOTE_DRAFT_MODIFIED(409),
	WECHAT_ALREADY_PUBLISHED(409),
	WECHAT_PUBLICATION_PENDING(409),
	WECHAT_PUBLISH_QUOTA_EXCEEDED(429),
	WECHAT_JOB_ALREADY_RUNNING(409, "jobId"),
	WECHAT_JOB_NOT_FOUND(404),
	WECHAT_JOB_NOT_RETRYABLE(409),
	WECHAT_UNKNOWN_RESULT_CONFIRMATION_REQUIRED(409),
	WECHAT_SETTINGS_VERSION_CONFLICT(409, "currentVersion", "lastModifiedBy"),
	WECHAT_UPSTREAM_UNAVAILABLE(502),
	WECHAT_UPSTREAM_TIMEOUT(504),
	WECHAT_REMOTE_ARTICLE_NOT_FOUND(404),
	WECHAT_ALREADY_IMPORTED(409, "articleId"),
	WECHAT_IMPORT_SOURCE_UNSUPPORTED(400),
	WECHAT_COLUMN_INVALID(400),
	WECHAT_IMPORT_FAILED(502);

	private final int httpStatus;
	private final List<String> messageArgNames;

	WechatErrorCode(int httpStatus, String... messageArgNames) {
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
