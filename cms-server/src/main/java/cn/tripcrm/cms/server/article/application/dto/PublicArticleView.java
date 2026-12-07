package cn.tripcrm.cms.server.article.application.dto;

import java.time.Instant;
import java.util.List;

/**
 * 站点前台的正文详情读模型。遮蔽在后端完成：无订阅权利时正文字段为 null，
 * 响应里根本不存在正文的任何形态，而不是先下发再由前端隐藏。
 * preview 恒等于 summary——不存在按比例截断或"更多"分隔符。
 */
public record PublicArticleView(String slug, String title, String summary, String preview,
		String bodyMarkdown, String bodyHtml, String columnCode, String columnName, List<TagView> tags,
		Instant publishedAt, String authorUsername, long views, String accessPolicy, String coverMediaUrl,
		SeoView seo) {

	public record TagView(Long id, String name) {
	}

	/** SEO 给出原值与兜底后的有效值；分享图已拼成完整地址（未配置前缀时为 null）。 */
	public record SeoView(String title, String description, List<String> keywords, String shareImageUrl,
			String effectiveTitle, String effectiveDescription) {
	}
}
