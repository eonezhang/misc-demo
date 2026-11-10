package cn.tripcrm.cms.server.tag.interfaces;

import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.tag.application.TagAdministration;
import cn.tripcrm.cms.server.tag.application.TagCreationResult;
import cn.tripcrm.cms.server.tag.interfaces.dto.CreateTagRequest;
import cn.tripcrm.cms.server.tag.interfaces.dto.DeactivateTagRequest;
import cn.tripcrm.cms.server.tag.interfaces.dto.MergeTagRequest;
import cn.tripcrm.cms.server.tag.interfaces.dto.RenameTagRequest;
import cn.tripcrm.cms.server.tag.interfaces.dto.TagResponse;
import cn.tripcrm.cms.server.tag.interfaces.dto.TagVocabularyResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/**
 * 标签词表的后台端点。鉴权不在 URL 上而在应用层：读要求本站成员，
 * 创造要求 tag:attach，改名/合并/停用/删除各要求对应 Permission；非成员统一 404，权限不足 403。
 */
@Tag(name = "后台-标签治理", description = "站点标签词表的创建、改名、合并、停用与删除")
@SecurityRequirement(name = "SessionAuth")
@RestController
public class AdminTagController {

	private final TagAdministration tags;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminTagController(TagAdministration tags, CurrentStaffAccount currentStaffAccount) {
		this.tags = tags;
		this.currentStaffAccount = currentStaffAccount;
	}

	/** 新建回 201 并带 Location；复用既有标签回 200，二者都返回同一个标签。 */
	@Operation(summary = "创建或解析标签", description = "创建新标签或解析已存在标签。新建返回 201 及 Location；若名称已存在（不区分大小写）则复用并返回 200。需要本站 tag:attach 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/tags")
	public ResponseEntity<TagResponse> create(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@RequestBody CreateTagRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		TagCreationResult result = tags.resolveOrCreate(siteCode, actorId(authentication), request.name());
		TagResponse body = TagResponse.of(result.tag());
		return result.created()
				? ResponseEntity.created(URI.create("/api/admin/sites/" + siteCode + "/tags/" + body.id()))
						.body(body)
				: ResponseEntity.ok(body);
	}

	@Operation(summary = "查询站点标签词表", description = "查询指定站点的全量标签列表（含停用标签）及单篇绑定上限。操作人必须是本站成员或 SUPER_ADMIN。")
	@GetMapping("/api/admin/sites/{siteCode}/tags")
	public TagVocabularyResponse vocabulary(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(hidden = true) Authentication authentication) {
		return TagVocabularyResponse.of(tags.vocabulary(siteCode, actorId(authentication)));
	}

	@Operation(summary = "重命名标签", description = "通过乐观锁修改标签名称。需要本站 tag:manage 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PutMapping("/api/admin/sites/{siteCode}/tags/{tagId}")
	public TagResponse rename(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "标签 ID", example = "101")
			@PathVariable Long tagId,
			@RequestBody RenameTagRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		requireExpectedVersion(request.expectedVersion());
		return TagResponse.of(tags.rename(siteCode, actorId(authentication), tagId, request.name(),
				request.expectedVersion()));
	}

	@Operation(summary = "合并标签", description = "将源标签的所有文章引用转入目标标签并物理清除源标签。需要本站 tag:manage 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/tags/{tagId}/merge")
	public TagResponse merge(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "待合并的源标签 ID", example = "101")
			@PathVariable Long tagId,
			@RequestBody MergeTagRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		requireExpectedVersion(request.expectedVersion());
		if (request.targetTagId() == null) {
			throw new InvalidTagRequestException("targetTagId", "TARGET_TAG_ID_REQUIRED");
		}
		return TagResponse.of(tags.merge(siteCode, actorId(authentication), tagId, request.targetTagId(),
				request.expectedVersion()));
	}

	@Operation(summary = "停用标签", description = "停用标签，使其无法被新文章绑定，但存量引用保留。需要本站 tag:manage 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/tags/{tagId}/deactivate")
	public TagResponse deactivate(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "标签 ID", example = "101")
			@PathVariable Long tagId,
			@RequestBody DeactivateTagRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		requireExpectedVersion(request.expectedVersion());
		return TagResponse.of(tags.deactivate(siteCode, actorId(authentication), tagId,
				request.expectedVersion()));
	}

	@Operation(summary = "删除标签", description = "删除无文章引用的孤立标签（引用计数大于 0 时禁止删除）。需要本站 tag:manage 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@DeleteMapping("/api/admin/sites/{siteCode}/tags/{tagId}")
	public ResponseEntity<Void> delete(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "标签 ID", example = "101")
			@PathVariable Long tagId,
			@Parameter(hidden = true) Authentication authentication) {
		tags.delete(siteCode, actorId(authentication), tagId);
		return ResponseEntity.noContent().build();
	}

	private void requireExpectedVersion(Long expectedVersion) {
		if (expectedVersion == null) {
			throw new InvalidTagRequestException("expectedVersion", "EXPECTED_VERSION_REQUIRED");
		}
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
