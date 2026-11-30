package cn.tripcrm.cms.server.wechat.interfaces.dto;

import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

@Schema(description = "公众号任务分页查询参数")
public record WechatJobQueryParams(
		@Schema(description = "按文章过滤", example = "1001")
		@Positive(message = "{validation.WECHAT_ARTICLE_ID_INVALID}")
		Long articleId,

		@Schema(description = "任务类型", example = "SYNC_DRAFT")
		@OneOf(values = {"SYNC_DRAFT", "UPDATE_DRAFT", "SUBMIT_PUBLICATION", "DELETE_DRAFT", "IMPORT_ARTICLE"},
				ignoreCase = false, message = "{validation.WECHAT_JOB_OPERATION_INVALID}")
		String operation,

		@Schema(description = "任务状态", example = "FAILED")
		@OneOf(values = {"PENDING", "RUNNING", "SUCCEEDED", "FAILED", "UNKNOWN"},
				ignoreCase = false, message = "{validation.WECHAT_JOB_STATE_INVALID}")
		String state,

		@Schema(description = "页码（从 0 开始）", example = "0", defaultValue = "0")
		@Min(value = 0, message = "{validation.PAGE_OUT_OF_RANGE}")
		Integer page,

		@Schema(description = "每页大小（1-100）", example = "20", defaultValue = "20")
		@Min(value = 1, message = "{validation.SIZE_OUT_OF_RANGE}")
		@Max(value = 100, message = "{validation.SIZE_OUT_OF_RANGE}")
		Integer size
) {
	public WechatJobQueryParams {
		page = page == null ? 0 : page;
		size = size == null ? 20 : size;
	}
}
