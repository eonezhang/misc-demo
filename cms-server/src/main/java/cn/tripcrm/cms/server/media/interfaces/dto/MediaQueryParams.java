package cn.tripcrm.cms.server.media.interfaces.dto;

import cn.tripcrm.cms.server.common.interfaces.validation.IsoInstant;
import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import cn.tripcrm.cms.server.media.domain.MediaFilter;
import cn.tripcrm.cms.server.media.domain.MediaTypeFilter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.Instant;

/** 媒体库分页检索查询参数。 */
public record MediaQueryParams(
		@Schema(description = "页码（从 0 开始）", example = "0", defaultValue = "0")
		@Min(value = 0, message = "{validation.PAGE_OUT_OF_RANGE}")
		Integer page,
		@Schema(description = "每页大小（1-100）", example = "20", defaultValue = "20")
		@Min(value = 1, message = "{validation.SIZE_OUT_OF_RANGE}")
		@Max(value = 100, message = "{validation.SIZE_OUT_OF_RANGE}")
		Integer size,
		@Schema(description = "媒体类型或大类过滤（如 IMAGE、VIDEO、JPG、MP4）", example = "IMAGE")
		@OneOf(values = {"IMAGE", "AUDIO", "VIDEO", "JPG", "PNG", "GIF", "WEBP", "MP3", "WAV", "MP4"},
				message = "{validation.UNKNOWN_TYPE}")
		String type,
		@Schema(description = "原始文件名模糊检索关键字", example = "banner")
		String q,
		@Schema(description = "上传人员工账号 ID", example = "1001")
		Long uploaderId,
		@Schema(description = "上传起始时间 (ISO-8601)", example = "2026-11-01T00:00:00Z")
		@IsoInstant(message = "{validation.INVALID_TIMESTAMP}")
		String createdFrom,
		@Schema(description = "上传截止时间 (ISO-8601)", example = "2026-11-30T23:59:59Z")
		@IsoInstant(message = "{validation.INVALID_TIMESTAMP}")
		String createdTo) {

	public MediaQueryParams {
		page = page == null ? 0 : page;
		size = size == null ? 20 : size;
	}

	public MediaFilter toFilter() {
		return new MediaFilter(MediaTypeFilter.parse(type), q, uploaderId, parseInstant(createdFrom),
				parseInstant(createdTo));
	}

	private static Instant parseInstant(String value) {
		return value == null || value.isBlank() ? null : Instant.parse(value.strip());
	}
}
