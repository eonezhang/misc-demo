package cn.tripcrm.cms.server.article.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** 撤回请求体：expectedVersion + 必填理由（落在审核留痕里）。 */
@Schema(description = "撤回已发布文章请求")
public record WithdrawArticleRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本一致）", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,
		@Schema(description = "撤回理由（必填，将记入审核留痕）", example = "收到法务合规整改通知，临时下线整改", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.REASON_REQUIRED}")
		String reason) {
}
