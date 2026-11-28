package cn.tripcrm.cms.server.article.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 提审请求体：携带 expectedVersion 与一句可选的提交说明。 */
@Schema(description = "提交文章审核请求")
public record SubmitArticleRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本一致）", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,
		@Schema(description = "提审说明或修改摘要备注", example = "已根据编辑反馈补充第二章节案例，请审阅")
		String note) {
}
