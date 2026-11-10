package cn.tripcrm.cms.server.interfaces.rest.tag;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.application.tag.TagAdministration;
import cn.tripcrm.cms.server.application.tag.TagCreationResult;
import cn.tripcrm.cms.server.interfaces.rest.tag.dto.CreateTagRequest;
import cn.tripcrm.cms.server.interfaces.rest.tag.dto.DeactivateTagRequest;
import cn.tripcrm.cms.server.interfaces.rest.tag.dto.MergeTagRequest;
import cn.tripcrm.cms.server.interfaces.rest.tag.dto.RenameTagRequest;
import cn.tripcrm.cms.server.interfaces.rest.tag.dto.TagResponse;
import cn.tripcrm.cms.server.interfaces.rest.tag.dto.TagVocabularyResponse;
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
@RestController
public class AdminTagController {

	private final TagAdministration tags;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminTagController(TagAdministration tags, CurrentStaffAccount currentStaffAccount) {
		this.tags = tags;
		this.currentStaffAccount = currentStaffAccount;
	}

	/** 新建回 201 并带 Location；复用既有标签回 200，二者都返回同一个标签。 */
	@PostMapping("/api/admin/sites/{siteCode}/tags")
	public ResponseEntity<TagResponse> create(@PathVariable String siteCode,
			@RequestBody CreateTagRequest request, Authentication authentication) {
		TagCreationResult result = tags.resolveOrCreate(siteCode, actorId(authentication), request.name());
		TagResponse body = TagResponse.of(result.tag());
		return result.created()
				? ResponseEntity.created(URI.create("/api/admin/sites/" + siteCode + "/tags/" + body.id()))
						.body(body)
				: ResponseEntity.ok(body);
	}

	@GetMapping("/api/admin/sites/{siteCode}/tags")
	public TagVocabularyResponse vocabulary(@PathVariable String siteCode, Authentication authentication) {
		return TagVocabularyResponse.of(tags.vocabulary(siteCode, actorId(authentication)));
	}

	@PutMapping("/api/admin/sites/{siteCode}/tags/{tagId}")
	public TagResponse rename(@PathVariable String siteCode, @PathVariable Long tagId,
			@RequestBody RenameTagRequest request, Authentication authentication) {
		requireExpectedVersion(request.expectedVersion());
		return TagResponse.of(tags.rename(siteCode, actorId(authentication), tagId, request.name(),
				request.expectedVersion()));
	}

	@PostMapping("/api/admin/sites/{siteCode}/tags/{tagId}/merge")
	public TagResponse merge(@PathVariable String siteCode, @PathVariable Long tagId,
			@RequestBody MergeTagRequest request, Authentication authentication) {
		requireExpectedVersion(request.expectedVersion());
		if (request.targetTagId() == null) {
			throw new InvalidTagRequestException("targetTagId", "TARGET_TAG_ID_REQUIRED");
		}
		return TagResponse.of(tags.merge(siteCode, actorId(authentication), tagId, request.targetTagId(),
				request.expectedVersion()));
	}

	@PostMapping("/api/admin/sites/{siteCode}/tags/{tagId}/deactivate")
	public TagResponse deactivate(@PathVariable String siteCode, @PathVariable Long tagId,
			@RequestBody DeactivateTagRequest request, Authentication authentication) {
		requireExpectedVersion(request.expectedVersion());
		return TagResponse.of(tags.deactivate(siteCode, actorId(authentication), tagId,
				request.expectedVersion()));
	}

	@DeleteMapping("/api/admin/sites/{siteCode}/tags/{tagId}")
	public ResponseEntity<Void> delete(@PathVariable String siteCode, @PathVariable Long tagId,
			Authentication authentication) {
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
