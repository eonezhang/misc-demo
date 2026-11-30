package cn.tripcrm.cms.server.wechat.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "公众号内容预览请求")
public record WechatPreviewRequest(
		@Schema(description = "期望的文章版本号", example = "7", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,

		@Schema(description = "封面媒体 ID；缺省时使用文章封面", example = "3001")
		@Positive(message = "{validation.WECHAT_MEDIA_ID_INVALID}")
		Long coverMediaId
) {
}
