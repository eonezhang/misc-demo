package cn.tripcrm.cms.server.site.domain;

import cn.tripcrm.cms.server.common.error.ErrorCode;

import java.util.List;

/** 站点、站点配置与站点成员模块错误码。 */
public enum SiteErrorCode implements ErrorCode {

	INVALID_SITE_REQUEST(400),
	INVALID_SITE_TOGGLE(400),
	SITE_CODE_CONFLICT(409),
	INVALID_SITE_CONFIG(400),
	UNKNOWN_CONFIG_KEY(400),
	CONFIG_VERSION_CONFLICT(409, "key", "currentVersion", "lastModifiedBy"),
	// 站点不存在与站点已停用共用这一个码与同一段文案，公开接口因此不泄露停用事实。
	SITE_NOT_FOUND(404),
	INVALID_SITE_MEMBERSHIP(400),
	MEMBER_NOT_FOUND(404);

	private final int httpStatus;
	private final List<String> messageArgNames;

	SiteErrorCode(int httpStatus, String... messageArgNames) {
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
