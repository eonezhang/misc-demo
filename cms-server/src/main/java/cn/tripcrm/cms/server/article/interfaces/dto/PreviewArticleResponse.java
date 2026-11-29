package cn.tripcrm.cms.server.article.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "正文预览结果")
public record PreviewArticleResponse(
		@Schema(description = "渲染并净化后的 HTML，media:// 已替换为可访问地址") String html) {
}
