package cn.tripcrm.cms.server.wechat.domain.value;

/**
 * freepublish/get 的 publish_status 映射；未知数值一律落为 FAILED，
 * 不让平台新增状态把领域对象变成不可解释的值。
 */
public enum WechatPublishStatus {

	NONE, PUBLISHING, PUBLISHED, ORIGINALITY_FAILED, FAILED, PLATFORM_REVIEW_REJECTED,
	DELETED, BANNED;

	public static WechatPublishStatus fromWeChatCode(int code) {
		return switch (code) {
			case 0 -> PUBLISHED;
			case 1 -> PUBLISHING;
			case 2 -> ORIGINALITY_FAILED;
			case 4 -> PLATFORM_REVIEW_REJECTED;
			case 5 -> DELETED;
			case 6 -> BANNED;
			default -> FAILED;
		};
	}

	public boolean published() {
		return this == PUBLISHED;
	}

	public boolean pending() {
		return this == PUBLISHING;
	}
}
