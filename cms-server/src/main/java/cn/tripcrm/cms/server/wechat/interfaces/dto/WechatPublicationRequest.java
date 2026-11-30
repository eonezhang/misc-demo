package cn.tripcrm.cms.server.wechat.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

@Schema(description = "提交公众号发布请求")
public record WechatPublicationRequest(
		@Schema(description = "期望的文章版本号", example = "7", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,

		@Schema(description = "必须为 true，确认已知发布不可撤销", example = "true",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@AssertTrue(message = "{validation.WECHAT_IRREVERSIBLE_CONFIRMATION_REQUIRED}")
		boolean confirmIrreversible
) {
}
