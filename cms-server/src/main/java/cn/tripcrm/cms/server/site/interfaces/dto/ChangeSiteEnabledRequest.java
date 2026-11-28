package cn.tripcrm.cms.server.site.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 站点启停请求体；没有物理删除，只能改这个开关。 */
@Schema(description = "修改站点启用状态请求")
public record ChangeSiteEnabledRequest(
		@Schema(description = "是否启用站点", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.SITE_ENABLED_REQUIRED}")
		Boolean enabled) {
}
