package cn.tripcrm.cms.server.interfaces.rest.media;

import cn.tripcrm.cms.server.application.media.MediaAssetView;
import cn.tripcrm.cms.server.application.media.MediaDeletionService;
import cn.tripcrm.cms.server.application.media.MediaLibraryPage;
import cn.tripcrm.cms.server.application.media.MediaLibraryQuery;
import cn.tripcrm.cms.server.application.media.MediaUploadService;
import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.domain.media.MediaCategory;
import cn.tripcrm.cms.server.domain.media.MediaFilter;
import cn.tripcrm.cms.server.domain.media.MediaType;
import cn.tripcrm.cms.server.interfaces.rest.media.dto.MediaResponse;
import cn.tripcrm.cms.server.interfaces.rest.common.dto.PageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 媒体后台端点（工单 07 上传/列表，工单 14 删除）。上传要求本站成员且持 media:upload，
 * 列表只要求本站成员，删除要求 media:delete；非成员与不存在的站点统一 404。
 *
 * <p>应用不提供任何媒体读取接口，也不提供覆盖式更新接口：文件一经写入不可就地替换，
 * 改动一律新建媒体资产。对外完整地址 = 站点配置的媒体访问前缀 + 库内相对地址，由 nginx
 * 直接服务（ADR-0005）。
 *
 * <p>刻意的已知风险（不要"顺手修掉"）：媒体文件对所有知道地址的人永久可取，包括未发布
 * 与已撤回内容的配图。直出不做签名、不鉴权，唯一的越权防线是不可猜的文件名与 nginx
 * 关闭目录列表；这是 ADR-0005 接受的代价。
 */
@RestController
public class AdminMediaController {

	private final MediaUploadService uploads;
	private final MediaLibraryQuery library;
	private final MediaDeletionService deletions;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminMediaController(MediaUploadService uploads, MediaLibraryQuery library,
			MediaDeletionService deletions, CurrentStaffAccount currentStaffAccount) {
		this.uploads = uploads;
		this.library = library;
		this.deletions = deletions;
		this.currentStaffAccount = currentStaffAccount;
	}

	/** multipart 流式上传；成功回 201 与媒体标识、类型、相对地址、原始文件名、缩略图相对地址。 */
	@PostMapping(value = "/api/admin/sites/{siteCode}/media", consumes = "multipart/form-data")
	public ResponseEntity<MediaResponse> upload(@PathVariable String siteCode,
			@RequestParam("file") MultipartFile file, Authentication authentication) {
		MediaAssetView view = uploads.upload(siteCode, actorId(authentication), file);
		return ResponseEntity.status(HttpStatus.CREATED).body(MediaResponse.of(view));
	}

	/** 分页检索：type（格式或 IMAGE/AUDIO/VIDEO）、q（原始文件名模糊）、uploaderId、时间区间。 */
	@GetMapping("/api/admin/sites/{siteCode}/media")
	public PageResponse<MediaResponse> list(@PathVariable String siteCode,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String type,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) Long uploaderId,
			@RequestParam(required = false) String createdFrom,
			@RequestParam(required = false) String createdTo,
			Authentication authentication) {
		validatePaging(page, size);
		MediaFilter filter = new MediaFilter(parseTypes(type), q, uploaderId,
				parseInstant(createdFrom, "createdFrom"), parseInstant(createdTo, "createdTo"));
		MediaLibraryPage result = library.list(siteCode, actorId(authentication), filter, page, size);
		List<MediaResponse> items = result.items().stream().map(MediaResponse::of).toList();
		return PageResponse.of(items, result.total(), page, size);
	}

	/** 删除：被任何 Revision/PublishedVersion 引用的媒体 409，否则移除原图与缩略图文件（工单 14）。 */
	@DeleteMapping("/api/admin/sites/{siteCode}/media/{mediaId}")
	public ResponseEntity<Void> delete(@PathVariable String siteCode, @PathVariable Long mediaId,
			Authentication authentication) {
		deletions.delete(siteCode, actorId(authentication), mediaId);
		return ResponseEntity.noContent().build();
	}

	private void validatePaging(int page, int size) {
		if (page < 0) {
			throw new InvalidMediaQueryException("page", "PAGE_OUT_OF_RANGE");
		}
		if (size < 1 || size > 100) {
			throw new InvalidMediaQueryException("size", "SIZE_OUT_OF_RANGE");
		}
	}

	private Set<MediaType> parseTypes(String type) {
		if (type == null || type.isBlank()) {
			return Set.of();
		}
		for (MediaCategory category : MediaCategory.values()) {
			if (category.name().equalsIgnoreCase(type)) {
				return Arrays.stream(MediaType.values())
						.filter(mediaType -> mediaType.category() == category)
						.collect(Collectors.toSet());
			}
		}
		return MediaType.byCode(type)
				.map(Set::of)
				.orElseThrow(() -> new InvalidMediaQueryException("type", "UNKNOWN_TYPE"));
	}

	private Instant parseInstant(String value, String field) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Instant.parse(value);
		} catch (DateTimeParseException e) {
			throw new InvalidMediaQueryException(field, "INVALID_TIMESTAMP");
		}
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
