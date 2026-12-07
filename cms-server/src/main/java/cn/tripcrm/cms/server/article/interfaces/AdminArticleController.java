package cn.tripcrm.cms.server.article.interfaces;

import cn.tripcrm.cms.server.article.application.write.ArticleAdministration;
import cn.tripcrm.cms.server.article.interfaces.dto.ArticleResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.CreateArticleRequest;
import cn.tripcrm.cms.server.article.interfaces.dto.PreviewArticleRequest;
import cn.tripcrm.cms.server.article.interfaces.dto.PreviewArticleResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.UpdateArticleRequest;
import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@Tag(name = "后台-文章草稿", description = "文章草稿的创建、保存与详情查询")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_ARTICLE_REQUEST")
@RestController
public class AdminArticleController {

	private final ArticleAdministration articles;
	private final CurrentStaffAccount currentStaffAccount;
	private final ArticleWebMapper mapper;

	public AdminArticleController(ArticleAdministration articles, CurrentStaffAccount currentStaffAccount,
			ArticleWebMapper mapper) {
		this.articles = articles;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	/** 新建回 201 并带 Location；只填标题也能存为草稿。 */
	@Operation(summary = "新建文章草稿", description = "创建新草稿。标题必填，其余字段可选。新建草稿作者归属当前操作人，初始状态为 DRAFT。需要本站 article:create 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles")
	public ResponseEntity<ArticleResponse> create(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Valid @RequestBody CreateArticleRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		ArticleResponse body = mapper.toArticleResponse(articles.create(siteCode, actorId(authentication),
				mapper.toCommand(request)));
		return ResponseEntity.created(URI.create("/api/admin/sites/" + siteCode + "/articles/" + body.id()))
				.body(body);
	}

	@Operation(summary = "查询文章详情", description = "查询指定文章的完整草稿/线上详情、SEO 设置及提审警告。需要本站成员且持有 article:readAny 权限（或作者本人）。")
	@GetMapping("/api/admin/sites/{siteCode}/articles/{articleId}")
	public ArticleResponse get(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toArticleResponse(articles.get(siteCode, actorId(authentication), articleId));
	}

	/** 保存草稿：携带 expectedVersion；被他人改过时 409 并给出对方版本与最后修改人。 */
	@Operation(summary = "保存文章草稿", description = "更新文章内容、栏目、标签及 SEO 设置。必须提供 expectedVersion 乐观锁版本号，仅作者本人可修改草稿。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PutMapping("/api/admin/sites/{siteCode}/articles/{articleId}")
	public ArticleResponse update(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@Valid @RequestBody UpdateArticleRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toArticleResponse(articles.update(siteCode, actorId(authentication), articleId,
				mapper.toCommand(request)));
	}

	@Operation(summary = "预览文章正文", description = "用与保存相同的渲染器把 Markdown 渲染并净化为 HTML，media:// 替换为可访问地址，不落库。需要本站成员。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles/preview")
	public PreviewArticleResponse preview(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Valid @RequestBody PreviewArticleRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		return new PreviewArticleResponse(
				articles.previewBody(siteCode, actorId(authentication), request.bodyMarkdown()));
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
