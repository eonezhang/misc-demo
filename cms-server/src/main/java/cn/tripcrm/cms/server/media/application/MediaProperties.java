package cn.tripcrm.cms.server.media.application;

import cn.tripcrm.cms.server.media.domain.MediaUploadLimits;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.nio.file.Path;

/**
 * 媒体的运维参数（spec §站点配置：这些不进十二个站点配置键，走 application.yml）。
 * 大小上限用 DataSize 承载，避免散落的魔法字节数；缩略图长边即生成时的目标尺寸。
 */
@ConfigurationProperties(prefix = "cms.media")
public record MediaProperties(Path storageRoot, DataSize maxImageSize, DataSize maxAudioVideoSize,
		int thumbnailLongEdge, long maxImagePixels) {

	public MediaProperties {
		if (storageRoot == null) {
			throw new IllegalStateException("cms.media.storage-root must be configured");
		}
		if (maxImageSize == null || maxImageSize.toBytes() <= 0
				|| maxAudioVideoSize == null || maxAudioVideoSize.toBytes() <= 0) {
			throw new IllegalStateException("cms.media size limits must be positive DataSize values");
		}
		if (thumbnailLongEdge <= 0) {
			throw new IllegalStateException("cms.media.thumbnail-long-edge must be positive");
		}
		if (maxImagePixels <= 0) {
			throw new IllegalStateException("cms.media.max-image-pixels must be positive");
		}
	}

	public MediaUploadLimits limits() {
		return new MediaUploadLimits(maxImageSize.toBytes(), maxAudioVideoSize.toBytes(), thumbnailLongEdge);
	}
}
