package cn.tripcrm.cms.server.interfaces.rest.article;

import cn.tripcrm.cms.server.application.article.ArticleAdministration;
import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.ArticleResponse;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.CreateArticleRequest;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.UpdateArticleRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/**
 * 文章草稿的后台端点。鉴权不在 URL 上而在应用层：写要求 article:create / article:update
 * 且只有作者能改自己的草稿；读要求 article:readAny（或作者本人）；非成员统一 404。
 */
@RestController
public class AdminArticleController {

	private final ArticleAdministration articles;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminArticleController(ArticleAdministration articles, CurrentStaffAccount currentStaffAccount) {
		this.articles = articles;
		this.currentStaffAccount = currentStaffAccount;
	}

	/** 新建回 201 并带 Location；只填标题也能存为草稿。 */
	@PostMapping("/api/admin/sites/{siteCode}/articles")
	public ResponseEntity<ArticleResponse> create(@PathVariable String siteCode,
			@RequestBody CreateArticleRequest request, Authentication authentication) {
		ArticleResponse body = ArticleResponse.of(articles.create(siteCode, actorId(authentication),
				request.toApplicationCommand()));
		return ResponseEntity.created(URI.create("/api/admin/sites/" + siteCode + "/articles/" + body.id()))
				.body(body);
	}

	@GetMapping("/api/admin/sites/{siteCode}/articles/{articleId}")
	public ArticleResponse get(@PathVariable String siteCode, @PathVariable long articleId,
			Authentication authentication) {
		return ArticleResponse.of(articles.get(siteCode, actorId(authentication), articleId));
	}

	/** 保存草稿：携带 expectedVersion；被他人改过时 409 并给出对方版本与最后修改人。 */
	@PutMapping("/api/admin/sites/{siteCode}/articles/{articleId}")
	public ArticleResponse update(@PathVariable String siteCode, @PathVariable long articleId,
			@RequestBody UpdateArticleRequest request, Authentication authentication) {
		return ArticleResponse.of(articles.update(siteCode, actorId(authentication), articleId,
				request.toApplicationCommand()));
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
