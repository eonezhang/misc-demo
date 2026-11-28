package cn.tripcrm.cms.server.column.interfaces;

import cn.tripcrm.cms.server.column.application.ColumnAdministration;
import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.interfaces.dto.ColumnNodeResponse;
import cn.tripcrm.cms.server.column.interfaces.dto.ColumnTreeResponse;
import cn.tripcrm.cms.server.column.interfaces.dto.CreateColumnRequest;
import cn.tripcrm.cms.server.column.interfaces.dto.UpdateColumnRequest;
import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
 * 栏目树的后台端点。鉴权不在 URL 上：读取要求本站成员（EDITOR 与 AUDITOR 只读），
 * 写入还要求 column:manage，非成员统一 404；角色不持有写权限时 403。
 */
@Tag(name = "后台-栏目治理", description = "站点栏目树的创建、查询、更新与删除")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_COLUMN_REQUEST")
@RestController
public class AdminColumnController {

	private final ColumnAdministration columns;
	private final CurrentStaffAccount currentStaffAccount;
	private final ColumnWebMapper mapper;

	public AdminColumnController(ColumnAdministration columns, CurrentStaffAccount currentStaffAccount,
			ColumnWebMapper mapper) {
		this.columns = columns;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "创建栏目", description = "在指定站点下创建顶级栏目或子栏目。需要本站 column:manage 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/columns")
	public ResponseEntity<ColumnNodeResponse> create(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Valid @RequestBody CreateColumnRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		Column created = columns.create(siteCode, actorId(authentication), request.code(), request.name(),
				request.parentCode(), request.sortOrder());
		return ResponseEntity.created(URI.create("/api/admin/sites/" + siteCode + "/columns/" + created.id()))
				.body(mapper.toNodeResponse(created));
	}

	@Operation(summary = "查询后台栏目树", description = "查询指定站点完整的栏目层级树结构（包含已停用栏目）。操作人必须是本站成员或 SUPER_ADMIN。")
	@GetMapping("/api/admin/sites/{siteCode}/columns")
	public ColumnTreeResponse tree(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toTreeResponse(columns.treeAsMember(siteCode, actorId(authentication)));
	}

	@Operation(summary = "更新栏目", description = "通过乐观锁更新栏目编码、名称、排序权重或启用状态（不支持改挂父栏目）。需要本站 column:manage 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PutMapping("/api/admin/sites/{siteCode}/columns/{columnId}")
	public ColumnNodeResponse update(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "栏目 ID", example = "101")
			@PathVariable Long columnId,
			@Valid @RequestBody UpdateColumnRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		Column updated = columns.update(siteCode, actorId(authentication), columnId, request.code(),
				request.name(), request.sortOrder(), request.enabled(), request.expectedVersion());
		return mapper.toNodeResponse(updated);
	}

	@Operation(summary = "删除栏目", description = "删除空栏目（有子栏目或关联文章的栏目禁止删除）。需要本站 column:manage 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@DeleteMapping("/api/admin/sites/{siteCode}/columns/{columnId}")
	public ResponseEntity<Void> delete(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "栏目 ID", example = "101")
			@PathVariable Long columnId,
			@Parameter(hidden = true) Authentication authentication) {
		columns.delete(siteCode, actorId(authentication), columnId);
		return ResponseEntity.noContent().build();
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
