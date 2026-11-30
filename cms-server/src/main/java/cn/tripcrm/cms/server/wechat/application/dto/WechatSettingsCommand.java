package cn.tripcrm.cms.server.wechat.application.dto;

/** 账号非敏感设置的一次编辑。 */
public record WechatSettingsCommand(long expectedVersion, boolean enabled, String defaultAuthor,
		boolean commentEnabled, boolean onlyFansCanComment) {
}
