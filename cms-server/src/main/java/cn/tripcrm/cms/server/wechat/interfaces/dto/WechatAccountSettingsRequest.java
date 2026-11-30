package cn.tripcrm.cms.server.wechat.interfaces.dto;

import cn.tripcrm.cms.server.wechat.domain.WechatAccount;
import cn.tripcrm.cms.server.wechat.interfaces.validation.ValidWechatCommentSettings;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 账号非敏感设置；appId/appSecret 不属于 HTTP 契约。 */
@ValidWechatCommentSettings
@Schema(description = "公众号账号设置更新请求")
public record WechatAccountSettingsRequest(
		@Schema(description = "期望的当前版本号", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,

		@Schema(description = "是否启用本站公众号同步", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.REQUIRED}")
		Boolean enabled,

		@Schema(description = "默认作者（公众号作者上限 8 字）", example = "编辑部")
		@Size(max = WechatAccount.MAX_AUTHOR_LENGTH, message = "{validation.WECHAT_AUTHOR_TOO_LONG}")
		String defaultAuthor,

		@Schema(description = "是否开启留言", example = "false", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.REQUIRED}")
		Boolean commentEnabled,

		@Schema(description = "是否仅粉丝可留言", example = "false", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.REQUIRED}")
		Boolean onlyFansCanComment
) {
	public WechatAccountSettingsRequest {
		defaultAuthor = defaultAuthor == null ? null : defaultAuthor.strip();
	}
}
