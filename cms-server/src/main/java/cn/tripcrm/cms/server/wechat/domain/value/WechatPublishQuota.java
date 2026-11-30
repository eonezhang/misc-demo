package cn.tripcrm.cms.server.wechat.domain.value;

import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.LocalDate;

/** 按账号、按自然日的发布配额；微信不提供余额查询，这里是本地记账。 */
public record WechatPublishQuota(LocalDate date, int limit, int used) {

	public WechatPublishQuota {
		if (limit < 0 || used < 0) {
			throw new IllegalArgumentException("quota counters must not be negative");
		}
	}

	public int remaining() {
		return Math.max(0, limit - used);
	}

	public void requireAvailable() {
		if (remaining() <= 0) {
			throw new BusinessException(WechatErrorCode.WECHAT_PUBLISH_QUOTA_EXCEEDED);
		}
	}
}
