package cn.tripcrm.cms.server.media.domain;

/** 媒体上传大小与缩略图尺寸限制值对象。 */
public record MediaUploadLimits(long maxImageBytes, long maxAudioVideoBytes, int thumbnailLongEdge) {

	public MediaUploadLimits {
		if (maxImageBytes <= 0 || maxAudioVideoBytes <= 0) {
			throw new IllegalArgumentException("media upload byte limits must be positive");
		}
		if (thumbnailLongEdge <= 0) {
			throw new IllegalArgumentException("thumbnailLongEdge must be positive");
		}
	}

	public long maxBytesFor(MediaType type) {
		return type.isImage() ? maxImageBytes : maxAudioVideoBytes;
	}
}
