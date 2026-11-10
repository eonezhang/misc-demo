package cn.tripcrm.cms.server.interfaces.rest.article;

import cn.tripcrm.cms.server.application.article.ArticlePublicationService;
import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.ArticleResponse;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.VoidScheduledPublicationRequest;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.WithdrawArticleRequest;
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
@RestController
public class AdminArticlePublicationController {

	private final ArticlePublicationService publications;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminArticlePublicationController(ArticlePublicationService publications,
			CurrentStaffAccount currentStaffAccount) {
		this.publications = publications;
		this.currentStaffAccount = currentStaffAccount;
	}

	/** 撤回：理由必填；成功后线上状态为已撤回，前台该 slug 立即 404。 */
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/withdrawal")
	public ArticleResponse withdraw(@PathVariable String siteCode, @PathVariable long articleId,
			@RequestBody WithdrawArticleRequest request, Authentication authentication) {
		return ArticleResponse.of(publications.withdraw(siteCode, actorId(authentication), articleId,
				request.expectedVersion(), request.reason()));
	}

	/** 作废预约：清空时间、审核阶段仍为已通过，落一条"预约发布作废"留痕；未上线内容没有撤回。 */
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/scheduled-publication/void")
	public ArticleResponse voidSchedule(@PathVariable String siteCode, @PathVariable long articleId,
			@RequestBody VoidScheduledPublicationRequest request, Authentication authentication) {
		return ArticleResponse.of(publications.voidSchedule(siteCode, actorId(authentication), articleId,
				request.expectedVersion()));
	}

	/** 软删终态：仍在线上或已通过的内容被拒（409），必须先撤回。 */
	@DeleteMapping("/api/admin/sites/{siteCode}/articles/{articleId}")
	public ResponseEntity<Void> delete(@PathVariable String siteCode, @PathVariable long articleId,
			Authentication authentication) {
		publications.delete(siteCode, actorId(authentication), articleId);
		return ResponseEntity.noContent().build();
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
