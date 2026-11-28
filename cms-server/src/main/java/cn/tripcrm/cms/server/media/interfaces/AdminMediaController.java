package cn.tripcrm.cms.server.media.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.media.application.MediaAssetView;
import cn.tripcrm.cms.server.media.application.MediaDeletionService;
import cn.tripcrm.cms.server.media.application.MediaLibraryPage;
import cn.tripcrm.cms.server.media.application.MediaLibraryQuery;
import cn.tripcrm.cms.server.media.application.MediaUploadService;
import cn.tripcrm.cms.server.media.application.UploadedFile;
import cn.tripcrm.cms.server.media.interfaces.dto.MediaQueryParams;
import cn.tripcrm.cms.server.media.interfaces.dto.MediaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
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

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.List;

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
@Tag(name = "后台-媒体库", description = "媒体资源流式上传、列表检索与软删保护")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_MEDIA_REQUEST")
@RestController
public class AdminMediaController {

	private final MediaUploadService uploads;
	private final MediaLibraryQuery library;
	private final MediaDeletionService deletions;
	private final CurrentStaffAccount currentStaffAccount;
	private final MediaWebMapper mapper;

	public AdminMediaController(MediaUploadService uploads, MediaLibraryQuery library,
			MediaDeletionService deletions, CurrentStaffAccount currentStaffAccount, MediaWebMapper mapper) {
		this.uploads = uploads;
		this.library = library;
		this.deletions = deletions;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	/** multipart 流式上传；成功回 201 与媒体标识、类型、相对地址、原始文件名、缩略图相对地址。 */
	@Operation(summary = "流式上传媒体文件", description = "支持图片（JPEG/PNG/WEBP/GIF/SVG 等，上限 10MB）与音视频（MP3/WAV/MP4 等，上限 200MB）。流式落盘直存，图片自动生成等比缩略图。对外访问 URL 由 nginx 提供直出。需要本站 media:upload 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping(value = "/api/admin/sites/{siteCode}/media", consumes = "multipart/form-data")
	public ResponseEntity<MediaResponse> upload(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "待上传的媒体文件", required = true)
			@RequestParam("file") MultipartFile file,
			@Parameter(hidden = true) Authentication authentication) {
		MediaAssetView view = uploads.upload(siteCode, actorId(authentication), adapt(file));
		return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(view));
	}

	private static UploadedFile adapt(MultipartFile file) {
		return new UploadedFile() {
			@Override
			public String originalFilename() {
				return file.getOriginalFilename();
			}

			@Override
			public boolean isEmpty() {
				return file.isEmpty();
			}

			@Override
			public InputStream openStream() throws IOException {
				return file.getInputStream();
			}
		};
	}

	/** 分页检索：type（格式或 IMAGE/AUDIO/VIDEO）、q（原始文件名模糊）、uploaderId、时间区间。 */
	@Operation(summary = "分页检索媒体库", description = "分页查询本站已上传的媒体资产。支持按类型/分类过滤、原始文件名模糊搜索、上传人及时间范围筛选。需要本站成员权限。")
	@GetMapping("/api/admin/sites/{siteCode}/media")
	public PageResponse<MediaResponse> list(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@ParameterObject @Valid MediaQueryParams query,
			@Parameter(hidden = true) Authentication authentication) {
		MediaLibraryPage result = library.list(siteCode, actorId(authentication), query.toFilter(),
				query.page(), query.size());
		List<MediaResponse> items = result.items().stream().map(mapper::toResponse).toList();
		return PageResponse.of(items, result.total(), query.page(), query.size());
	}

	/** 删除：被任何 Revision/PublishedVersion 引用的媒体 409，否则移除原图与缩略图文件（工单 14）。 */
	@Operation(summary = "删除媒体文件", description = "软删除指定的媒体文件。若媒体已被任何文章草稿（Revision）或线上发布版本（PublishedVersion）作为封面图或正文引用，拒绝删除并返回 409。需要本站 media:delete 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@DeleteMapping("/api/admin/sites/{siteCode}/media/{mediaId}")
	public ResponseEntity<Void> delete(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "媒体资产 ID", example = "3001")
			@PathVariable Long mediaId,
			@Parameter(hidden = true) Authentication authentication) {
		deletions.delete(siteCode, actorId(authentication), mediaId);
		return ResponseEntity.noContent().build();
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
