package cn.tripcrm.cms.server.application.media;

import cn.tripcrm.cms.server.domain.media.MediaAsset;
import cn.tripcrm.cms.server.domain.media.MediaAssetRepository;
import cn.tripcrm.cms.server.domain.media.MediaRejectedException;
import cn.tripcrm.cms.server.domain.media.MediaStorage;
import cn.tripcrm.cms.server.domain.media.MediaType;
import cn.tripcrm.cms.server.domain.media.ThumbnailGenerator;
import cn.tripcrm.cms.server.domain.site.RolePermissionRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.site.SiteMembership;
import cn.tripcrm.cms.server.domain.site.SiteMembershipRepository;
import cn.tripcrm.cms.server.domain.site.SiteNotFoundException;
import cn.tripcrm.cms.server.domain.site.SiteRepository;
import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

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

	private static final int MAX_ORIGINAL_FILENAME_LENGTH = 512;
	private static final int SIGNATURE_HEADER_BYTES = 12;

	private final SiteRepository sites;
	private final SiteMembershipRepository memberships;
	private final RolePermissionRepository rolePermissions;
	private final StaffAccountRepository accounts;
	private final MediaStorage storage;
	private final ThumbnailGenerator thumbnails;
	private final MediaAssetRepository repository;
	private final MediaAddressFactory addresses;
	private final MediaProperties properties;
	private final Clock clock;

	public MediaUploadService(SiteRepository sites, SiteMembershipRepository memberships,
			RolePermissionRepository rolePermissions, StaffAccountRepository accounts,
			MediaStorage storage, ThumbnailGenerator thumbnails, MediaAssetRepository repository,
			MediaAddressFactory addresses, MediaProperties properties, Clock clock) {
		this.sites = sites;
		this.memberships = memberships;
		this.rolePermissions = rolePermissions;
		this.accounts = accounts;
		this.storage = storage;
		this.thumbnails = thumbnails;
		this.repository = repository;
		this.addresses = addresses;
		this.properties = properties;
		this.clock = clock;
	}

	public MediaAssetView upload(String siteCode, Long actorId, MultipartFile file) {
		Site site = requireUploader(siteCode, actorId);
		String originalFilename = requireFilename(file.getOriginalFilename());
		MediaType type = requireAllowedType(originalFilename);
		if (file.isEmpty()) {
			throw new MediaRejectedException(MediaRejectedException.Reason.EMPTY);
		}

		MediaAddressFactory.MediaAddresses address = addresses.addresses(site.siteCode(), type);
		String originalRelative = address.original();
		String thumbnailRelative = type.isImage() ? address.thumbnail() : null;
		long maxBytes = type.isImage()
				? properties.maxImageSize().toBytes()
				: properties.maxAudioVideoSize().toBytes();

		MediaAsset saved;
		try {
			long size = writeOriginal(file, originalRelative, maxBytes);
			if (type.isImage()) {
				writeThumbnail(originalRelative, thumbnailRelative);
			} else {
				verifySignature(originalRelative, type);
			}
			saved = repository.save(MediaAsset.create(site.id(), type, originalFilename, originalRelative,
					thumbnailRelative, size, actorId, Instant.now(clock)));
		} catch (RuntimeException e) {
			// 解码/缩略图/签名/入库任一失败：已写入的两个文件都不留存（尽力回滚）。
			storage.delete(originalRelative);
			if (thumbnailRelative != null) {
				storage.delete(thumbnailRelative);
			}
			throw e;
		}
		return MediaAssetView.of(saved, usernameOf(actorId));
	}

	private long writeOriginal(MultipartFile file, String relative, long maxBytes) {
		try (InputStream in = file.getInputStream()) {
			return storage.write(relative, in, maxBytes);
		} catch (IOException e) {
			throw new MediaRejectedException(MediaRejectedException.Reason.STORAGE_ERROR);
		}
	}

	private void writeThumbnail(String originalRelative, String thumbnailRelative) {
		byte[] jpeg;
		try (InputStream in = storage.open(originalRelative)) {
			jpeg = thumbnails.generateJpeg(in, properties.thumbnailLongEdge());
		} catch (IOException e) {
			throw new MediaRejectedException(MediaRejectedException.Reason.STORAGE_ERROR);
		}
		storage.write(thumbnailRelative, new ByteArrayInputStream(jpeg), jpeg.length);
	}

	private void verifySignature(String originalRelative, MediaType type) {
		byte[] header;
		try (InputStream in = storage.open(originalRelative)) {
			header = in.readNBytes(SIGNATURE_HEADER_BYTES);
		} catch (IOException e) {
			throw new MediaRejectedException(MediaRejectedException.Reason.STORAGE_ERROR);
		}
		if (!type.matchesSignature(header)) {
			throw new MediaRejectedException(MediaRejectedException.Reason.SIGNATURE_MISMATCH, type.extension());
		}
	}

	private String usernameOf(Long actorId) {
		return accounts.findById(actorId).map(StaffAccount::username).orElse(null);
	}

	private String requireFilename(String filename) {
		if (filename == null || filename.isBlank()) {
			throw new MediaRejectedException(MediaRejectedException.Reason.INVALID_FILENAME);
		}
		String trimmed = filename.strip();
		if (trimmed.length() > MAX_ORIGINAL_FILENAME_LENGTH) {
			throw new MediaRejectedException(MediaRejectedException.Reason.INVALID_FILENAME);
		}
		return trimmed;
	}

	private MediaType requireAllowedType(String originalFilename) {
		int dot = originalFilename.lastIndexOf('.');
		String extension = (dot < 0 || dot == originalFilename.length() - 1)
				? ""
				: originalFilename.substring(dot + 1);
		if ("webp".equalsIgnoreCase(extension)) {
			throw new MediaRejectedException(MediaRejectedException.Reason.WEBP_NOT_ALLOWED, extension);
		}
		return MediaType.byExtension(extension)
				.orElseThrow(() -> new MediaRejectedException(MediaRejectedException.Reason.UNSUPPORTED_TYPE,
						extension));
	}

	private Site requireUploader(String siteCode, Long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new SiteNotFoundException(siteCode));
		SiteMembership membership = memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.orElseThrow(() -> new SiteNotFoundException(siteCode));
		if (!rolePermissions.permissionsOf(membership.role()).contains(Permission.MEDIA_UPLOAD)) {
			throw new MediaAccessDeniedException();
		}
		return site;
	}
}
