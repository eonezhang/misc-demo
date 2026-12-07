package cn.tripcrm.cms.server.article.interfaces;

import cn.tripcrm.cms.server.article.application.query.ArticleDiffQuery;
import cn.tripcrm.cms.server.article.interfaces.dto.ArticleDiffResponse;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台版本差异端点：比较当前线上内容与活动 Revision。授权在应用层裁定
 * （作者 / article:readAny / 可访问审核队列的审核人；非本站成员统一 404），URL 不承载授权判断。
 */
@Tag(name = "后台-文章版本差异", description = "当前线上版本与活动 Revision 的结构化差异")
@SecurityRequirement(name = "SessionAuth")
@RestController
public class AdminArticleDiffController {

	private final ArticleDiffQuery diffs;
	private final CurrentStaffAccount currentStaffAccount;
	private final ArticleWebMapper mapper;

	public AdminArticleDiffController(ArticleDiffQuery diffs, CurrentStaffAccount currentStaffAccount,
			ArticleWebMapper mapper) {
		this.diffs = diffs;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "查询文章版本差异",
			description = "返回当前 PublishedVersion 与活动 Revision 的字段级、标签与 LF 行级正文差异，以及双方版本号。"
					+ "首次发布时 baseline 为 null；没有活动 Revision 时返回 409 ARTICLE_DIFF_NOT_AVAILABLE。"
					+ "需要本站成员且为作者、持 article:readAny 或可审核该内容。")
	@GetMapping("/api/admin/sites/{siteCode}/articles/{articleId}/diff")
	public ArticleDiffResponse diff(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toDiffResponse(diffs.diff(siteCode, actorId(authentication), articleId));
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
