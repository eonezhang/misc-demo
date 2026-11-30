package cn.tripcrm.cms.server.wechat.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "公众号任务重试请求")
public record WechatJobRetryRequest(
		@Schema(description = "任务为 UNKNOWN 时必须为 true，确认已核对公众号后台结果", example = "false")
		boolean confirmUnknownResult,

		@Schema(description = "公众号草稿被修改后是否为 true，确认覆盖公众号侧内容",
				example = "false", defaultValue = "false")
		Boolean confirmOverwriteRemote
) {

	/** 缺省视为未确认，避免旧客户端因新增字段被拒绝。 */
	public WechatJobRetryRequest {
		confirmOverwriteRemote = Boolean.TRUE.equals(confirmOverwriteRemote);
	}
}
