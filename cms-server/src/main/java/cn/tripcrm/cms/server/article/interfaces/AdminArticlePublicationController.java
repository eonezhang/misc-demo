package cn.tripcrm.cms.server.article.interfaces;

import cn.tripcrm.cms.server.article.application.write.ArticlePublicationService;
import cn.tripcrm.cms.server.article.interfaces.dto.ArticleResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.VoidScheduledPublicationRequest;
import cn.tripcrm.cms.server.article.interfaces.dto.WithdrawArticleRequest;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 线上事实的两个后台动作：撤回与软删。权限由应用层裁定（article:withdraw / article:delete），
 * 非本站成员统一 404；URL 不承载任何授权判断。
 */
@Tag(name = "后台-发布与撤回", description = "已发布文章的撤回、作废预约与软删除")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_ARTICLE_REQUEST")
@RestController
public class AdminArticlePublicationController {

	private final ArticlePublicationService publications;
	private final CurrentStaffAccount currentStaffAccount;
	private final ArticleWebMapper mapper;

	public AdminArticlePublicationController(ArticlePublicationService publications,
			CurrentStaffAccount currentStaffAccount, ArticleWebMapper mapper) {
		this.publications = publications;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	/** 撤回：理由必填；成功后线上状态为已撤回，前台该 slug 立即 404。 */
	@Operation(summary = "撤回已发布文章", description = "将已上线文章从前台撤回，reason 必填并落入留痕。撤回后前台对应 slug 立即返回 404。需要本站 article:withdraw 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/withdrawal")
	public ArticleResponse withdraw(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@Valid @RequestBody WithdrawArticleRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toArticleResponse(publications.withdraw(siteCode, actorId(authentication), articleId,
				request.expectedVersion(), request.reason()));
	}

	/** 作废预约：清空时间、审核阶段仍为已通过，落一条"预约发布作废"留痕；未上线内容没有撤回。 */
	@Operation(summary = "作废预约发布", description = "取消已通过审核文章的预约排期时间，保留审核通过状态并记录作废留痕。需要本站 article:review 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/scheduled-publication/cancellation")
	public ArticleResponse voidSchedule(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@Valid @RequestBody VoidScheduledPublicationRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toArticleResponse(publications.voidSchedule(siteCode, actorId(authentication), articleId,
				request.expectedVersion()));
	}

	/** 软删终态：仍在线上或已通过的内容被拒（409），必须先撤回。 */
	@Operation(summary = "软删除文章", description = "将文章标记为软删除。若文章仍在线上或已通过审核，必须先撤回后方可删除。需要本站 article:delete 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@DeleteMapping("/api/admin/sites/{siteCode}/articles/{articleId}")
	public ResponseEntity<Void> delete(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@Parameter(hidden = true) Authentication authentication) {
		publications.delete(siteCode, actorId(authentication), articleId);
		return ResponseEntity.noContent().build();
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
