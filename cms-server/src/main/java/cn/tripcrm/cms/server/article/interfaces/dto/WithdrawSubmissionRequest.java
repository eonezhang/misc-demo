package cn.tripcrm.cms.server.article.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 撤回提交请求体：只带 expectedVersion，撤回不写理由。 */
@Schema(description = "撤回提审请求")
public record WithdrawSubmissionRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本一致）", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion) {
}
