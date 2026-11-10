package cn.tripcrm.cms.server.interfaces.rest.media.dto;

import cn.tripcrm.cms.server.application.media.MediaAssetView;

import java.time.Instant;

/**
 * 单个媒体的响应。返回的是相对存储地址（含缩略图相对地址），完整对外地址由站点配置的
 * 媒体访问前缀拼出（ADR-0005）；音视频的 thumbnailRelativeAddress 为 null。
 */
public record MediaResponse(Long id, String type, String category, String originalFilename,
		String relativeAddress, String thumbnailRelativeAddress, long sizeBytes,
		long uploaderId, String uploaderUsername, Instant uploadedAt) {

	public static MediaResponse of(MediaAssetView view) {
		return new MediaResponse(view.id(), view.type(), view.category(), view.originalFilename(),
				view.relativeAddress(), view.thumbnailRelativeAddress(), view.sizeBytes(),
				view.uploaderId(), view.uploaderUsername(), view.uploadedAt());
	}
}
