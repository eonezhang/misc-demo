package cn.tripcrm.cms.server.article.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 作废预约的请求体：只需要携带当前版本，避免清掉别人刚推进的预约。 */
@Schema(description = "作废预约发布请求")
public record VoidScheduledPublicationRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本一致）", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion) {
}
