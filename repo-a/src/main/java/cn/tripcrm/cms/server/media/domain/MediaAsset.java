package cn.tripcrm.cms.server.media.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * 媒体聚合（GLOSSARY: MediaAsset）：一个由存储抽象托管的文件。库里只记录相对地址与元数据，
 * 原始文件名仅供展示与筛选、不进任何路径；文件一经写入不可就地替换，改动即新建资产。
 * 不可变，不含任何框架类型。
 */
public final class MediaAsset {

	private final Long id;
	private final Long siteId;
	private final MediaType type;
	private final String originalFilename;
	private final String relativeAddress;
	private final String thumbnailRelativeAddress;
	private final long sizeBytes;
	private final long uploaderId;
	private final Instant uploadedAt;

	private MediaAsset(Long id, Long siteId, MediaType type, String originalFilename, String relativeAddress,
			String thumbnailRelativeAddress, long sizeBytes, long uploaderId, Instant uploadedAt) {
		this.id = id;
		this.siteId = siteId;
		this.type = type;
		this.originalFilename = originalFilename;
		this.relativeAddress = relativeAddress;
		this.thumbnailRelativeAddress = thumbnailRelativeAddress;
		this.sizeBytes = sizeBytes;
		this.uploaderId = uploaderId;
		this.uploadedAt = uploadedAt;
	}

	/** 一次成功上传：音视频没有缩略图地址（null）。 */
	public static MediaAsset create(Long siteId, MediaType type, String originalFilename, String relativeAddress,
			String thumbnailRelativeAddress, long sizeBytes, long uploaderId, Instant uploadedAt) {
		return new MediaAsset(null,
				Objects.requireNonNull(siteId, "siteId"),
				Objects.requireNonNull(type, "type"),
				Objects.requireNonNull(originalFilename, "originalFilename"),
				Objects.requireNonNull(relativeAddress, "relativeAddress"),
				thumbnailRelativeAddress,
				sizeBytes,
				uploaderId,
				Objects.requireNonNull(uploadedAt, "uploadedAt"));
	}

	/** 从存储还原。 */
	public static MediaAsset stored(Long id, Long siteId, MediaType type, String originalFilename,
			String relativeAddress, String thumbnailRelativeAddress, long sizeBytes, long uploaderId,
			Instant uploadedAt) {
		return new MediaAsset(Objects.requireNonNull(id, "id"), siteId, type, originalFilename, relativeAddress,
				thumbnailRelativeAddress, sizeBytes, uploaderId, uploadedAt);
	}

	public Long id() {
		return id;
	}

	public Long siteId() {
		return siteId;
	}

	public MediaType type() {
		return type;
	}

	public MediaCategory category() {
		return type.category();
	}

	public String originalFilename() {
		return originalFilename;
	}

	public String relativeAddress() {
		return relativeAddress;
	}

	public String thumbnailRelativeAddress() {
		return thumbnailRelativeAddress;
	}

	public long sizeBytes() {
		return sizeBytes;
	}

	public long uploaderId() {
		return uploaderId;
	}

	public Instant uploadedAt() {
		return uploadedAt;
	}
}
