package cn.tripcrm.cms.server.media.application;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.staff.application.StaffUsernameResolver;
import cn.tripcrm.cms.server.media.domain.MediaAsset;
import cn.tripcrm.cms.server.media.domain.MediaAssetRepository;
import cn.tripcrm.cms.server.media.domain.MediaErrorCode;
import cn.tripcrm.cms.server.media.domain.MediaStorage;
import cn.tripcrm.cms.server.media.domain.MediaType;
import cn.tripcrm.cms.server.media.domain.MediaUploadLimits;
import cn.tripcrm.cms.server.media.domain.OriginalFilename;
import cn.tripcrm.cms.server.media.domain.ThumbnailGenerator;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;

/**
 * 媒体上传用例（工单 07）。授权在应用层：是本站成员且持 media:upload 才能上传；非成员统一 404。
 *
 * <p>落盘顺序与失败语义（spec §媒体与存储）：先流式写原文件 → 生成缩略图/核验文件头 → 插库；
 * 任一环节失败都删掉已写入的文件，绝不留半成品。写文件在数据库事务之外，插库自带事务。
 */
@Service
public class MediaUploadService {

	// 16 字节：覆盖 RIFF/WAVE 双 token，也给 ftyp 前置 8 字节填充 box 的合法 MP4 留窗口。
	private static final int SIGNATURE_HEADER_BYTES = 16;

	private final SiteContextAuthorizer authorizer;
	private final StaffUsernameResolver usernameResolver;
	private final MediaStorage storage;
	private final ThumbnailGenerator thumbnails;
	private final MediaAssetRepository repository;
	private final MediaAddressFactory addresses;
	private final MediaUploadLimits limits;
	private final Clock clock;

	public MediaUploadService(SiteContextAuthorizer authorizer, StaffUsernameResolver usernameResolver,
			MediaStorage storage, ThumbnailGenerator thumbnails, MediaAssetRepository repository,
			MediaAddressFactory addresses, MediaProperties properties, Clock clock) {
		this.authorizer = authorizer;
		this.usernameResolver = usernameResolver;
		this.storage = storage;
		this.thumbnails = thumbnails;
		this.repository = repository;
		this.addresses = addresses;
		this.limits = properties.limits();
		this.clock = clock;
	}

	public MediaAssetView upload(String siteCode, Long actorId, UploadedFile file) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.MEDIA_UPLOAD);
		OriginalFilename originalFilename = new OriginalFilename(file.originalFilename());
		MediaType type = originalFilename.resolveMediaType();
		if (file.isEmpty()) {
			throw BusinessException.invalidField(MediaErrorCode.INVALID_MEDIA_REQUEST, "file", "EMPTY");
		}

		MediaAddressFactory.MediaAddresses address = addresses.addresses(site.siteCode(), type);
		String originalRelative = address.original();
		String thumbnailRelative = type.isImage() ? address.thumbnail() : null;
		long maxBytes = limits.maxBytesFor(type);

		MediaAsset saved;
		try {
			long size = writeOriginal(file, originalRelative, maxBytes);
			if (type.isImage()) {
				writeThumbnail(originalRelative, thumbnailRelative);
			} else {
				verifySignature(originalRelative, type);
			}
			saved = repository.save(MediaAsset.create(site.id(), type, originalFilename.value(),
					originalRelative, thumbnailRelative, size, actorId, Instant.now(clock)));
		} catch (RuntimeException e) {
			// 解码/缩略图/签名/入库任一失败：已写入的两个文件都不留存（尽力回滚）。
			storage.delete(originalRelative);
			if (thumbnailRelative != null) {
				storage.delete(thumbnailRelative);
			}
			throw e;
		}
		return MediaAssetView.of(saved, usernameResolver.resolve(actorId));
	}

	private long writeOriginal(UploadedFile file, String relative, long maxBytes) {
		try (InputStream in = file.openStream()) {
			return storage.write(relative, in, maxBytes);
		} catch (IOException e) {
			throw BusinessException.withCause(MediaErrorCode.MEDIA_STORAGE_ERROR, e);
		}
	}

	private void writeThumbnail(String originalRelative, String thumbnailRelative) {
		byte[] jpeg;
		try (InputStream in = storage.open(originalRelative)) {
			jpeg = thumbnails.generateJpeg(in, limits.thumbnailLongEdge());
		} catch (IOException e) {
			throw BusinessException.withCause(MediaErrorCode.MEDIA_STORAGE_ERROR, e);
		}
		storage.write(thumbnailRelative, new ByteArrayInputStream(jpeg), jpeg.length);
	}

	private void verifySignature(String originalRelative, MediaType type) {
		byte[] header;
		try (InputStream in = storage.open(originalRelative)) {
			header = in.readNBytes(SIGNATURE_HEADER_BYTES);
		} catch (IOException e) {
			throw BusinessException.withCause(MediaErrorCode.MEDIA_STORAGE_ERROR, e);
		}
		if (!type.matchesSignature(header)) {
			throw new BusinessException(MediaErrorCode.MEDIA_SIGNATURE_MISMATCH);
		}
	}
}
