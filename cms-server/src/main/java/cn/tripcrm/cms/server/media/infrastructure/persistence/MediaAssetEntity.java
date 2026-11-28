package cn.tripcrm.cms.server.media.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** media_asset 表的形状（V8__create_media_asset.sql 是唯一权威）。 */
@Entity
@Table(name = "media_asset")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MediaAssetEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(nullable = false, length = 8)
	private String type;

	@Column(name = "original_filename", nullable = false, length = 512)
	private String originalFilename;

	@Column(name = "relative_address", nullable = false, length = 512)
	private String relativeAddress;

	@Column(name = "thumbnail_relative_address", length = 512)
	private String thumbnailRelativeAddress;

	@Column(name = "size_bytes", nullable = false)
	private long sizeBytes;

	@Column(name = "uploader_id", nullable = false)
	private long uploaderId;

	@Column(name = "uploaded_at", nullable = false)
	private Instant uploadedAt;

	/** 软删（停用）时刻；为空即有效。行保留以维持封面/SEO 分享图外键（工单 14）。 */
	@Column(name = "deleted_at")
	private Instant deletedAt;
}
