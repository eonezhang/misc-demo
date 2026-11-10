package cn.tripcrm.cms.server.column.interfaces;

import cn.tripcrm.cms.server.column.application.ColumnAdministration;
import cn.tripcrm.cms.server.column.application.ColumnConflictException;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.interfaces.dto.ColumnNodeResponse;
import cn.tripcrm.cms.server.column.interfaces.dto.ColumnTreeResponse;
import cn.tripcrm.cms.server.column.interfaces.dto.CreateColumnRequest;
import cn.tripcrm.cms.server.column.interfaces.dto.UpdateColumnRequest;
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
@RestController
public class AdminColumnController {

	private final ColumnAdministration columns;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminColumnController(ColumnAdministration columns, CurrentStaffAccount currentStaffAccount) {
		this.columns = columns;
		this.currentStaffAccount = currentStaffAccount;
	}

	@PostMapping("/api/admin/sites/{siteCode}/columns")
	public ResponseEntity<ColumnNodeResponse> create(@PathVariable String siteCode,
			@RequestBody CreateColumnRequest request, Authentication authentication) {
		Column created = columns.create(siteCode, actorId(authentication), request.code(), request.name(),
				request.parentCode(), request.sortOrder());
		return ResponseEntity.created(URI.create("/api/admin/sites/" + siteCode + "/columns/" + created.id()))
				.body(ColumnNodeResponse.of(created));
	}

	@GetMapping("/api/admin/sites/{siteCode}/columns")
	public ColumnTreeResponse tree(@PathVariable String siteCode, Authentication authentication) {
		return ColumnTreeResponse.of(columns.treeAsMember(siteCode, actorId(authentication)));
	}

	@PutMapping("/api/admin/sites/{siteCode}/columns/{columnId}")
	public ColumnNodeResponse update(@PathVariable String siteCode, @PathVariable Long columnId,
			@RequestBody UpdateColumnRequest request, Authentication authentication) {
		if (request.expectedVersion() == null) {
			throw new InvalidColumnRequestException("expectedVersion", "EXPECTED_VERSION_REQUIRED");
		}
		Column updated = columns.update(siteCode, actorId(authentication), columnId, request.code(),
				request.name(), request.sortOrder(), request.enabled(), request.expectedVersion());
		return ColumnNodeResponse.of(updated);
	}

	@DeleteMapping("/api/admin/sites/{siteCode}/columns/{columnId}")
	public ResponseEntity<Void> delete(@PathVariable String siteCode, @PathVariable Long columnId,
			Authentication authentication) {
		columns.delete(siteCode, actorId(authentication), columnId);
		return ResponseEntity.noContent().build();
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
