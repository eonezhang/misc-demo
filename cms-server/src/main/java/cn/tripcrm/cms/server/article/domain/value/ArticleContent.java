package cn.tripcrm.cms.server.article.domain.value;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.article.domain.value.AccessPolicy;
import cn.tripcrm.cms.server.article.domain.value.SeoMetadata;
import cn.tripcrm.cms.server.article.domain.value.SummaryLimit;
import cn.tripcrm.cms.server.common.error.BusinessException;

/**
 * 一份可编辑内容的完整快照：标题、摘要、Markdown 与渲染后的 HTML、封面、访问策略与 SEO。
 * Markdown 与 HTML 由写路径一起产生、一起入库（ADR-0003），因此这里两者必须同时给定。
 */
public record ArticleContent(String title, String summary, String bodyMarkdown, String bodyHtml,
		Long coverMediaId, AccessPolicy accessPolicy, SeoMetadata seo) {

	public static final int MAX_TITLE_LENGTH = ArticleTitle.MAX_LENGTH;
	public static final int MAX_BODY_LENGTH = 100000;

	public ArticleContent {
		title = new ArticleTitle(title).value();
		summary = summary == null ? "" : summary;
		bodyMarkdown = bodyMarkdown == null ? "" : bodyMarkdown;
		bodyHtml = bodyHtml == null ? "" : bodyHtml;
		accessPolicy = accessPolicy == null ? AccessPolicy.FREE : accessPolicy;
		seo = seo == null ? SeoMetadata.empty() : seo;
		if (bodyMarkdown.length() > MAX_BODY_LENGTH) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"bodyMarkdown", "BODY_TOO_LONG");
		}
		if (!isPlainText(summary)) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"summary", "SUMMARY_NOT_PLAIN_TEXT");
		}
	}

	/** 写路径创建内容快照：额外受站点配置的摘要长度上限约束；历史存储还原直接走规范构造器。 */
	public static ArticleContent create(String title, String summary, String bodyMarkdown, String bodyHtml,
			Long coverMediaId, AccessPolicy accessPolicy, SeoMetadata seo, SummaryLimit summaryLimit) {
		if (summaryLimit != null) {
			summaryLimit.verify(summary == null ? "" : summary);
		}
		return new ArticleContent(title, summary, bodyMarkdown, bodyHtml, coverMediaId, accessPolicy, seo);
	}

	/** 摘要独立于正文、永远对所有人可见；它是纯文本，不接受 HTML 标记。 */
	private static boolean isPlainText(String summary) {
		return !summary.matches("(?s).*<[/!a-zA-Z][^>]*>.*");
	}
}
