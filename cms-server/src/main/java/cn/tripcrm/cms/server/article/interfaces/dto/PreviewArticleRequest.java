package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "正文预览请求")
public record PreviewArticleRequest(
		@Schema(description = "Markdown 格式文章正文", example = "# 引言")
		@Size(max = ArticleContent.MAX_BODY_LENGTH, message = "{validation.BODY_TOO_LONG}") String bodyMarkdown) {
}
