package cn.tripcrm.cms.server.tag.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 合并：expectedVersion 守卫源标签，targetTagId 指向要把引用转入的目标标签。 */
@Schema(description = "合并标签请求")
public record MergeTagRequest(
		@Schema(description = "源标签当前版本号（乐观锁）", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,
		@Schema(description = "目标标签 ID（源标签的文章引用将全部转入该目标标签）", example = "102", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.TARGET_TAG_ID_REQUIRED}")
		Long targetTagId) {
}
