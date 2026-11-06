package cn.tripcrm.cms.server.application.media;

import cn.tripcrm.cms.server.domain.media.MediaAsset;

import java.time.Instant;

/** 媒体的读模型：上传与列表共用；附带上传者用户名便于留痕展示（权限上不按人隔离）。 */
public record MediaAssetView(Long id, String type, String category, String originalFilename,
		String relativeAddress, String thumbnailRelativeAddress, long sizeBytes,
		long uploaderId, String uploaderUsername, Instant uploadedAt) {

	public static MediaAssetView of(MediaAsset asset, String uploaderUsername) {
		return new MediaAssetView(asset.id(), asset.type().extension(), asset.category().name(),
				asset.originalFilename(), asset.relativeAddress(), asset.thumbnailRelativeAddress(),
				asset.sizeBytes(), asset.uploaderId(), uploaderUsername, asset.uploadedAt());
	}
}
