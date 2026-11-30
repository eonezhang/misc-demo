package cn.tripcrm.cms.server.wechat.domain.value;

/** 同步任务的生命周期；UNKNOWN 表示非幂等写调用超时，结果必须由人核对公众号后台。 */
public enum WechatSyncJobState {

	PENDING, RUNNING, SUCCEEDED, FAILED, UNKNOWN;

	public boolean active() {
		return this == PENDING || this == RUNNING;
	}

	public boolean retryable() {
		return this == FAILED || this == UNKNOWN;
	}
}
