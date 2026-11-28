package cn.tripcrm.cms.server.media.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * 媒体聚合（GLOSSARY: MediaAsset）：一个由存储抽象托管的文件。库里只记录相对地址与元数据，
 * 原始文件名仅供展示与筛选、不进任何路径；文件一经写入不可就地替换，改动即新建资产。
 * 不可变，不含任何框架类型。规范构造器供持久化映射还原；新建请使用 {@link #create}。
 */
public record MediaAsset(Long id, Long siteId, MediaType type, String originalFilename, String relativeAddress,
		String thumbnailRelativeAddress, long sizeBytes, long uploaderId, Instant uploadedAt) {

	public MediaAsset {
		Objects.requireNonNull(siteId, "siteId");
		Objects.requireNonNull(type, "type");
		Objects.requireNonNull(originalFilename, "originalFilename");
		Objects.requireNonNull(relativeAddress, "relativeAddress");
		Objects.requireNonNull(uploadedAt, "uploadedAt");
	}

	/** 一次成功上传：音视频没有缩略图地址（null）。 */
	public static MediaAsset create(Long siteId, MediaType type, String originalFilename, String relativeAddress,
			String thumbnailRelativeAddress, long sizeBytes, long uploaderId, Instant uploadedAt) {
		return new MediaAsset(null, siteId, type, originalFilename, relativeAddress,
				thumbnailRelativeAddress, sizeBytes, uploaderId, uploadedAt);
	}

	public MediaCategory category() {
		return type.category();
	}
}
