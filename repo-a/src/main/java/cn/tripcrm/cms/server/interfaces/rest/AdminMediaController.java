package cn.tripcrm.cms.server.interfaces.rest;

import cn.tripcrm.cms.server.application.media.MediaAssetView;
import cn.tripcrm.cms.server.application.media.MediaLibraryPage;
import cn.tripcrm.cms.server.application.media.MediaLibraryQuery;
import cn.tripcrm.cms.server.application.media.MediaUploadService;
import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.domain.media.MediaCategory;
import cn.tripcrm.cms.server.domain.media.MediaFilter;
import cn.tripcrm.cms.server.domain.media.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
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
 * 媒体后台端点（工单 07）。上传要求本站成员且持 media:upload，列表只要求本站成员；
 * 非成员与不存在的站点统一 404（由应用层裁定，不靠 URL 规则）。
 */
@RestController
public class AdminMediaController {

	private final MediaUploadService uploads;
	private final MediaLibraryQuery library;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminMediaController(MediaUploadService uploads, MediaLibraryQuery library,
			CurrentStaffAccount currentStaffAccount) {
		this.uploads = uploads;
		this.library = library;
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
