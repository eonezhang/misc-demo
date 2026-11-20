package cn.tripcrm.cms.server.media.interfaces.dto;

import cn.tripcrm.cms.server.media.application.MediaAssetView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 单个媒体的响应。返回的是相对存储地址（含缩略图相对地址），完整对外地址由站点配置的
 * 媒体访问前缀拼出（ADR-0005）；音视频的 thumbnailRelativeAddress 为 null。
 */
@Schema(description = "媒体资产明细响应")
public record MediaResponse(
		@Schema(description = "媒体资产 ID", example = "3001")
		Long id,
		@Schema(description = "媒体具体格式代码（如 JPEG, PNG, WEBP, MP4 等）", example = "JPEG")
		String type,
		@Schema(description = "媒体大类（IMAGE：图片，AUDIO：音频，VIDEO：视频）", example = "IMAGE")
		String category,
		@Schema(description = "上传时的原始文件名", example = "banner-2026.jpg")
		String originalFilename,
		@Schema(description = "文件库内存储相对路径（完整 URL 需拼接站点媒体访问前缀）", example = "2026/11/a1b2c3d4e5f6.jpg")
		String relativeAddress,
		@Schema(description = "图片缩略图存储相对路径（仅图片存在，音视频为 null）", example = "2026/11/a1b2c3d4e5f6_thumb.jpg")
		String thumbnailRelativeAddress,
		@Schema(description = "文件大小（字节数）", example = "1048576")
		long sizeBytes,
		@Schema(description = "上传人员工账号 ID", example = "1001")
		long uploaderId,
		@Schema(description = "上传人员工登录用户名", example = "editor_wang")
		String uploaderUsername,
		@Schema(description = "上传时间 (UTC)")
		Instant uploadedAt) {

	public static MediaResponse of(MediaAssetView view) {
		return new MediaResponse(view.id(), view.type(), view.category(), view.originalFilename(),
				view.relativeAddress(), view.thumbnailRelativeAddress(), view.sizeBytes(),
				view.uploaderId(), view.uploaderUsername(), view.uploadedAt());
	}
}
