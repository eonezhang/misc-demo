package cn.tripcrm.cms.server.wechat.application.dto;

/**
 * 一次草稿同步的入参；coverMediaId 为空表示沿用文章封面。
 * confirmOverwriteRemote 只在公众号侧草稿被修改后需要显式确认。
 */
public record WechatDraftSyncCommand(long expectedVersion, Long coverMediaId,
		boolean confirmOverwriteRemote) {
}
