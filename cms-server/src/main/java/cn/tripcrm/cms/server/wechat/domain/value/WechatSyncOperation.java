package cn.tripcrm.cms.server.wechat.domain.value;

/** 后台任务类型；一个 dedupe key 上同时只允许一个活动任务。 */
public enum WechatSyncOperation {

	SYNC_DRAFT, UPDATE_DRAFT, SUBMIT_PUBLICATION, DELETE_DRAFT, IMPORT_ARTICLE
}
